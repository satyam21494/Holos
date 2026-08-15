package com.bankvoiceagent.industry.utilities.file;

import com.bankvoiceagent.industry.utilities.MeterReading;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.bankvoiceagent.industry.utilities.UtilityCustomerClient;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Reads customer and meter data from a periodic export, and queues submissions for collection.
 *
 * <p>Expected layout, one directory per tenant so a shared root cannot leak across tenants:
 * <pre>
 *   &lt;root&gt;/&lt;tenantId&gt;/accounts.csv
 *   &lt;root&gt;/&lt;tenantId&gt;/outbound/meter-readings-YYYY-MM-DD.csv
 * </pre>
 *
 * <p>Snapshot columns, header row required:
 * {@code customerReference,accountNumber,meterId,servicePointId,active,lastReadingValue,lastReadingDate}
 *
 * <p><b>A submission here is queued, not confirmed.</b> The utility collects the outbound file and
 * may still reject a reading. The reference returned identifies our queued row, and operations
 * should reconcile rejections — this integration cannot tell the customer their reading was
 * accepted, only that it was taken.
 */
@Component
@EnableConfigurationProperties(FileUtilityProperties.class)
@ConditionalOnProperty(name = "agent.utilities.provider", havingValue = "file")
public class FileBasedUtilityCustomerClient implements UtilityCustomerClient {

    private static final Logger log = LoggerFactory.getLogger(FileBasedUtilityCustomerClient.class);

    private final FileUtilityProperties properties;

    /** Cached per tenant, invalidated when the file's modified time changes. */
    private final Map<String, Snapshot> snapshots = new LinkedHashMap<>();

    public FileBasedUtilityCustomerClient(FileUtilityProperties properties) {
        this.properties = properties;
    }

    @Override
    public Optional<UtilityAccount> findAccount(String tenantId, String customerReference) {
        if (customerReference == null || customerReference.isBlank()) {
            return Optional.empty();
        }
        return snapshot(tenantId)
                .map(snapshot -> snapshot.rows().get(customerReference.trim()))
                .map(row -> new UtilityAccount(
                        row.customerReference(),
                        mask(row.accountNumber()),
                        row.meterId(),
                        row.servicePointId(),
                        row.active()
                ));
    }

    @Override
    public Optional<MeterReading> lastReading(String tenantId, String meterId) {
        return snapshot(tenantId).flatMap(snapshot -> snapshot.rows().values().stream()
                .filter(row -> meterId != null && meterId.equals(row.meterId()))
                .findFirst()
                .flatMap(row -> row.lastReadingValue() == null
                        ? Optional.empty()
                        : Optional.of(new MeterReading(meterId, row.lastReadingValue(), row.lastReadingDate()))));
    }

    @Override
    public Optional<com.bankvoiceagent.industry.utilities.UtilityBill> currentBill(
            String tenantId,
            String accountReference
    ) {
        // The accounts snapshot carries no billing data. Returning empty makes the workflow say it
        // cannot see the bill and hand over, which is truthful — inventing a balance from a customer
        // export would be the worst possible failure on a billing call.
        return Optional.empty();
    }

    @Override
    public String submitReading(String tenantId, String meterId, long readingValue) {
        String reference = "flq_" + UUID.randomUUID();
        Path outbound = tenantDirectory(tenantId)
                .resolve(properties.getOutboundDirectory())
                .resolve("meter-readings-" + LocalDate.now() + ".csv");

        String row = String.join(",",
                reference,
                csv(meterId),
                String.valueOf(readingValue),
                Instant.now().toString()) + System.lineSeparator();

        try {
            Files.createDirectories(outbound.getParent());
            boolean isNew = Files.notExists(outbound);
            if (isNew) {
                Files.writeString(outbound, "reference,meterId,readingValue,submittedAt" + System.lineSeparator(),
                        StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
            Files.writeString(outbound, row, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            // A write we cannot persist must fail loudly: the executor turns this into a handoff,
            // which is right, because the customer's reading would otherwise be lost silently.
            throw new UncheckedIOException("Unable to queue the meter reading for collection.", exception);
        }
        return reference;
    }

    @Override
    public String providerName() {
        return "file";
    }

    private synchronized Optional<Snapshot> snapshot(String tenantId) {
        Path file = tenantDirectory(tenantId).resolve(properties.getAccountsFile());
        if (Files.notExists(file)) {
            log.warn("No utility snapshot for tenant {}", tenantId);
            return Optional.empty();
        }

        try {
            Instant modified = Files.getLastModifiedTime(file).toInstant();
            Duration age = Duration.between(modified, Instant.now());
            if (age.compareTo(properties.getMaximumSnapshotAge()) > 0) {
                // Refuse rather than answer confidently from a stale export.
                log.warn("Utility snapshot for tenant {} is {} hours old; refusing to serve it",
                        tenantId, age.toHours());
                return Optional.empty();
            }

            Snapshot cached = snapshots.get(tenantId);
            if (cached != null && cached.modified().equals(modified)) {
                return Optional.of(cached);
            }

            Snapshot loaded = new Snapshot(modified, parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
            snapshots.put(tenantId, loaded);
            return Optional.of(loaded);
        } catch (IOException exception) {
            log.warn("Unable to read the utility snapshot for tenant {}", tenantId, exception);
            return Optional.empty();
        }
    }

    private Map<String, Row> parse(List<String> lines) {
        Map<String, Row> rows = new LinkedHashMap<>();
        boolean header = true;
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            if (header) {
                header = false;
                continue;
            }
            List<String> cells = split(line);
            if (cells.size() < 5) {
                // A malformed row is skipped rather than failing the whole export: one bad line in a
                // utility extract must not take out every other customer's service.
                log.warn("Skipping a malformed row in the utility snapshot");
                continue;
            }
            Row row = new Row(
                    cells.get(0),
                    cells.get(1),
                    cells.get(2),
                    cells.get(3),
                    parseBoolean(cells.get(4)),
                    cells.size() > 5 ? parseLong(cells.get(5)) : null,
                    cells.size() > 6 ? parseDate(cells.get(6)) : null
            );
            rows.put(row.customerReference(), row);
        }
        return Map.copyOf(rows);
    }

    /** Minimal CSV split honouring double-quoted cells, which utility exports commonly emit. */
    private List<String> split(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (character == ',' && !quoted) {
                cells.add(cell.toString().trim());
                cell.setLength(0);
            } else {
                cell.append(character);
            }
        }
        cells.add(cell.toString().trim());
        return cells;
    }

    /**
     * Tenant directory, with the tenant id sanitised.
     *
     * <p>The tenant comes from trusted context, but a file path is the one place where a stray
     * separator would escape the tenant's own directory and read another's export. Defence in depth.
     */
    private Path tenantDirectory(String tenantId) {
        String safe = tenantId == null ? "" : tenantId.replaceAll("[^a-zA-Z0-9._-]", "");
        // Reject rather than rewrite. Silently turning "../../etc" into "....etc" would contain the
        // traversal but hide the fact that something upstream produced a tenant id it should not
        // have — which is a bug or an attack, and either way not a call to serve.
        if (safe.isBlank() || safe.equals(".") || safe.equals("..") || !safe.equals(tenantId)) {
            throw new IllegalArgumentException("A valid tenant is required to locate its utility export.");
        }
        return Path.of(properties.getRootDirectory(), safe);
    }

    private boolean parseBoolean(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("true") || normalized.equals("y") || normalized.equals("yes")
                || normalized.equals("1") || normalized.equals("active");
    }

    private Long parseLong(String value) {
        try {
            String digits = value == null ? "" : value.replaceAll("\\D", "");
            return digits.isEmpty() ? null : Long.parseLong(digits);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalDate.parse(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private String csv(String value) {
        return value == null ? "" : value.replace(",", " ");
    }

    private String mask(String accountNumber) {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }

    private record Snapshot(Instant modified, Map<String, Row> rows) {
    }

    private record Row(
            String customerReference,
            String accountNumber,
            String meterId,
            String servicePointId,
            boolean active,
            Long lastReadingValue,
            LocalDate lastReadingDate
    ) {
    }
}
