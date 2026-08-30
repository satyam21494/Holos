package com.holos.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Razorpay's real REST API — {@code POST /v1/customers} and {@code POST /v1/invoices} (the "create
 * with customer id" shape), confirmed against Razorpay's own published API reference rather than
 * assumed to match another vendor's conventions. HTTP Basic Auth, {@code key_id} as username and
 * {@code key_secret} as password, the same for every Razorpay endpoint.
 */
@Component
@EnableConfigurationProperties(RazorpayProperties.class)
public class RazorpayClient {

    private final ObjectMapper objectMapper;
    private final RazorpayProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public RazorpayClient(ObjectMapper objectMapper, RazorpayProperties properties) {
        this(objectMapper, properties, properties.getBaseUrl());
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Razorpay API, the same discipline every other HTTP client in this codebase follows. */
    RazorpayClient(ObjectMapper objectMapper, RazorpayProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String createCustomer(String name, String email, String contact) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("name", name);
        body.put("email", email);
        body.put("contact", contact);
        // Returns the existing customer instead of erroring if one with the same details already
        // exists -- the right default for "ensure a customer exists" rather than "create a new one".
        body.put("fail_existing", "0");

        JsonNode response = send("POST", "/v1/customers", body);
        return response.path("id").asText();
    }

    public RazorpayInvoiceResult createInvoice(
            String customerId, String description, long amountPaise, String currency, String notes
    ) {
        Map<String, Object> lineItem = Map.of(
                "name", description,
                "amount", amountPaise,
                "currency", currency,
                "quantity", 1
        );
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("type", "invoice");
        body.put("customer_id", customerId);
        body.put("line_items", List.of(lineItem));
        body.put("currency", currency);
        body.put("description", description);
        if (notes != null && !notes.isBlank()) {
            // Razorpay's own API rejects a plain string here with 400 BAD_REQUEST_ERROR
            // ("Notes should be provided as a dictionary") -- confirmed against the real test API,
            // not assumed. `notes` is free text describing the metered usage behind this invoice
            // (see BillingInvoiceService.generateInvoice), so it goes under one fixed key rather
            // than being parsed into multiple note entries.
            body.put("notes", Map.of("usage", notes));
        }

        JsonNode response = send("POST", "/v1/invoices", body);
        String shortUrl = response.path("short_url").isMissingNode() ? null : response.path("short_url").asText();
        return new RazorpayInvoiceResult(response.path("id").asText(), shortUrl);
    }

    /**
     * {@code POST /v1/orders} — the primitive Razorpay's Standard Checkout (the browser-modal
     * flow, distinct from {@link #createInvoice}'s hosted-invoice-page flow) needs a real order id
     * to open against. {@code payment_capture: 1} auto-captures on a successful payment rather
     * than requiring a separate manual-capture call — the standard, recommended default for this
     * flow (confirmed against Razorpay's own Orders API docs, not assumed). {@code receipt} is
     * genuinely optional on Razorpay's side; passed through only when the caller supplied one.
     */
    public RazorpayOrderResult createOrder(long amountPaise, String currency, String receipt) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("amount", amountPaise);
        body.put("currency", currency);
        body.put("payment_capture", 1);
        if (receipt != null && !receipt.isBlank()) {
            body.put("receipt", receipt);
        }

        JsonNode response = send("POST", "/v1/orders", body);
        return new RazorpayOrderResult(
                response.path("id").asText(),
                response.path("amount").asLong(amountPaise),
                response.path("currency").asText(currency)
        );
    }

    private JsonNode send(String method, String path, Map<String, Object> body) {
        try {
            String credentials = Base64.getEncoder().encodeToString(
                    (properties.getKeyId() + ":" + properties.getKeySecret()).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + credentials)
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RazorpayApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Razorpay API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Razorpay API call interrupted", ex);
        }
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String description = json.path("error").path("description").asText("");
            if (!description.isBlank()) {
                return "Razorpay call failed: " + description;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Razorpay call failed with HTTP " + statusCode;
    }
}
