package com.bankvoiceagent.industry.utilities.oracle;

import com.bankvoiceagent.industry.utilities.MeterReading;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.bankvoiceagent.industry.utilities.UtilityCustomerClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Oracle Utilities Customer Cloud Service adapter.
 *
 * <p>Built against Oracle's published REST endpoint paths. Disabled by default —
 * {@code agent.utilities.provider=oracle-ccs} switches it on, and until then the in-memory adapter
 * serves every workflow.
 *
 * <p><b>What is verified and what is not.</b> The endpoint paths are Oracle's published ones. The
 * JSON field names are not: Oracle documents the paths but not the response schemas on those pages,
 * and the payload varies with each implementation's configured business objects. Rather than guess
 * and read the wrong value silently, every field is a configurable JSON pointer
 * ({@link OracleCcsProperties.FieldMappings}) that an integrator sets once against their instance.
 * The shipped defaults are starting points, not verified mappings.
 *
 * <p>Reads that fail degrade to empty rather than throwing, because a customer information system
 * being briefly unavailable is an ordinary event on a live call and the workflow above has a
 * handoff path for it. Writes surface their failure, because silently losing a submitted meter
 * reading is worse than telling the customer it did not go through.
 */
@Component
@EnableConfigurationProperties(OracleCcsProperties.class)
@ConditionalOnProperty(name = "agent.utilities.provider", havingValue = "oracle-ccs")
public class OracleCcsUtilityCustomerClient implements UtilityCustomerClient {

    private static final Logger log = LoggerFactory.getLogger(OracleCcsUtilityCustomerClient.class);

    private final OracleCcsProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OracleCcsUtilityCustomerClient(OracleCcsProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build());
    }

    OracleCcsUtilityCustomerClient(
            OracleCcsProperties properties,
            ObjectMapper objectMapper,
            HttpClient httpClient
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public Optional<UtilityAccount> findAccount(String tenantId, String customerReference) {
        if (customerReference == null || customerReference.isBlank()) {
            return Optional.empty();
        }
        return get(path(properties.getPaths().getAccount(), customerReference))
                .map(body -> toAccount(customerReference, body));
    }

    @Override
    public Optional<MeterReading> lastReading(String tenantId, String meterId) {
        OracleCcsProperties.FieldMappings fields = properties.getFields();
        return get(path(properties.getPaths().getUsageTransactions(), meterId))
                .flatMap(body -> {
                    String value = text(body, fields.getReadingValue());
                    if (value == null || value.isBlank()) {
                        return Optional.empty();
                    }
                    try {
                        return Optional.of(new MeterReading(
                                meterId,
                                Long.parseLong(value.replaceAll("\\D", "")),
                                parseDate(text(body, fields.getReadingDate()))
                        ));
                    } catch (NumberFormatException exception) {
                        // A reading we cannot parse must not become a silent zero.
                        log.warn("Oracle returned an unparseable last reading for a meter");
                        return Optional.empty();
                    }
                });
    }

    @Override
    public Optional<com.bankvoiceagent.industry.utilities.UtilityBill> currentBill(
            String tenantId,
            String accountReference
    ) {
        OracleCcsProperties.FieldMappings fields = properties.getFields();
        return get(path(properties.getPaths().getBills(), accountReference)).flatMap(body -> {
            String amount = text(body, fields.getBillAmount());
            if (amount == null || amount.isBlank()) {
                return Optional.empty();
            }
            try {
                return Optional.of(new com.bankvoiceagent.industry.utilities.UtilityBill(
                        text(body, fields.getBillId()),
                        new java.math.BigDecimal(amount.replaceAll("[^0-9.]", "")),
                        "INR",
                        parseDate(text(body, fields.getBillDate())),
                        parseDate(text(body, fields.getBillDueDate())),
                        com.bankvoiceagent.industry.utilities.BillStatus.OPEN,
                        false,
                        null,
                        null
                ));
            } catch (RuntimeException exception) {
                // An unparseable amount must never become zero on a billing call.
                log.warn("Oracle returned an unparseable bill amount");
                return Optional.empty();
            }
        });
    }

    @Override
    public String submitReading(String tenantId, String meterId, long readingValue) {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("externalId", meterId);
        payload.put("measuredQuantity", readingValue);
        payload.put("source", "HOLOS_VOICE");

        JsonNode response = post(properties.getPaths().getUsageTransactions(), payload)
                .orElseThrow(() -> new OracleCcsException(
                        "Oracle did not accept the meter reading submission."));

        String reference = text(response, properties.getFields().getUsageTransactionId());
        if (reference == null || reference.isBlank()) {
            throw new OracleCcsException("Oracle accepted the reading but returned no reference.");
        }
        return reference;
    }

    @Override
    public String providerName() {
        return "oracle-ccs";
    }

    private UtilityAccount toAccount(String customerReference, JsonNode body) {
        OracleCcsProperties.FieldMappings fields = properties.getFields();
        String accountNumber = text(body, fields.getAccountNumber());
        return new UtilityAccount(
                customerReference,
                mask(accountNumber),
                text(body, fields.getMeterId()),
                text(body, fields.getServicePointId()),
                fields.getActiveStatusValue().equalsIgnoreCase(text(body, fields.getAccountStatus()))
        );
    }

    private Optional<JsonNode> get(String path) {
        try {
            HttpRequest request = requestBuilder(path).GET().build();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return Optional.empty();
            }
            if (response.statusCode() >= 400) {
                log.warn("Oracle CCS returned {} for a read", response.statusCode());
                return Optional.empty();
            }
            return Optional.of(objectMapper.readTree(response.body()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception exception) {
            // Reads degrade: the workflow above hands to a person rather than failing the call.
            log.warn("Oracle CCS read failed", exception);
            return Optional.empty();
        }
    }

    private Optional<JsonNode> post(String path, JsonNode payload) {
        try {
            HttpRequest request = requestBuilder(path)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Oracle CCS returned {} for a write", response.statusCode());
                return Optional.empty();
            }
            return Optional.of(objectMapper.readTree(response.body()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception exception) {
            log.warn("Oracle CCS write failed", exception);
            return Optional.empty();
        }
    }

    private HttpRequest.Builder requestBuilder(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(properties.getBaseUrl() + path))
                .timeout(properties.getTimeout())
                .header("Accept", "application/json")
                .header("Content-Type", "application/json");
        if (!properties.getAccessToken().isBlank()) {
            builder.header("Authorization", "Bearer " + properties.getAccessToken());
        }
        return builder;
    }

    private String path(String template, String id) {
        return template.replace("{id}", id);
    }

    /** Reads a configured JSON pointer, tolerating an absent node. */
    private String text(JsonNode body, String pointer) {
        if (body == null || pointer == null || pointer.isBlank()) {
            return null;
        }
        JsonNode node = body.at(pointer);
        return node.isMissingNode() || node.isNull() ? null : node.asText();
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(value.length() >= 10 ? value.substring(0, 10) : value);
        } catch (RuntimeException exception) {
            return LocalDate.now();
        }
    }

    private String mask(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }
}
