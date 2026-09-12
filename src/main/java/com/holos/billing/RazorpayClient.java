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

    /** {@code POST /v1/payments/{id}/refund} — confirmed against Razorpay's own Refunds API docs.
     * {@code amount} is genuinely optional on Razorpay's side (omitting it refunds the full
     * captured amount); this codebase always passes it explicitly since {@link
     * BillingRefundService} already knows the exact amount to refund and an explicit amount is
     * one less thing that can silently drift from what the caller intended. */
    public RazorpayRefundResult refundPayment(String razorpayPaymentId, long amountPaise, String notes) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("amount", amountPaise);
        if (notes != null && !notes.isBlank()) {
            // Same "notes must be a dictionary, not a string" API shape createInvoice already
            // learned the hard way against the real API -- applied here from the start.
            body.put("notes", Map.of("reason", notes));
        }

        JsonNode response = send("POST", "/v1/payments/" + razorpayPaymentId + "/refund", body);
        return new RazorpayRefundResult(
                response.path("id").asText(),
                response.path("amount").asLong(amountPaise),
                response.path("status").asText("processed")
        );
    }

    /** {@code GET /v1/payments?from=&to=&count=&skip=} — confirmed against Razorpay's own Payments
     * API docs: {@code from}/{@code to} are UNIX seconds, {@code count} maxes out at 100 per page,
     * {@code skip} pages through the rest. Paginates until a page comes back with fewer than 100
     * items (the real "no more pages" signal, not a guessed one), capped at 50 pages (5,000
     * payments) as a hard backstop against an unbounded loop if Razorpay's own pagination ever
     * misbehaves -- {@link BillingReconciliationService} is meant to run over a bounded recent
     * window (days, not years), so this ceiling is far above any real single run. */
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 50;

    public List<RazorpayPaymentRecord> listPayments(java.time.Instant from, java.time.Instant to) {
        List<RazorpayPaymentRecord> results = new java.util.ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            int skip = page * PAGE_SIZE;
            String path = "/v1/payments?from=" + from.getEpochSecond() + "&to=" + to.getEpochSecond()
                    + "&count=" + PAGE_SIZE + "&skip=" + skip;
            JsonNode response = send("GET", path, null);
            JsonNode items = response.path("items");
            if (!items.isArray() || items.isEmpty()) {
                break;
            }
            for (JsonNode item : items) {
                results.add(new RazorpayPaymentRecord(
                        item.path("id").asText(null),
                        item.path("order_id").isNull() ? null : item.path("order_id").asText(null),
                        item.path("invoice_id").isNull() ? null : item.path("invoice_id").asText(null),
                        item.path("amount").asLong(0),
                        item.path("currency").asText("INR"),
                        item.path("status").asText(null),
                        item.path("method").asText(null),
                        item.path("amount_refunded").asLong(0),
                        java.time.Instant.ofEpochSecond(item.path("created_at").asLong(0))
                ));
            }
            if (items.size() < PAGE_SIZE) {
                break;
            }
            if (page == MAX_PAGES - 1) {
                throw new IllegalStateException("Payment history exceeds the reconciliation limit; use a shorter date window.");
            }
        }
        return results;
    }

    /** At most 2 retries (3 attempts total) on a transient failure — a connection drop, a timeout,
     * or a 5xx from Razorpay's own side — with a short exponential backoff between them. A 4xx
     * (bad request, auth failure, a real business rejection like an invalid amount) is never
     * retried: retrying an error that will fail identically every time only adds latency, and for
     * a signature/auth failure specifically, retrying could look like probing. This is the "retry
     * with backoff" half of provider-outage robustness; see {@link RazorpayCircuitBreaker} for the
     * "stop hammering a provider that's genuinely down" half. */
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration INITIAL_BACKOFF = Duration.ofMillis(100);

    private final RazorpayCircuitBreaker circuitBreaker = new RazorpayCircuitBreaker();

    private JsonNode send(String method, String path, Map<String, Object> body) {
        circuitBreaker.assertClosed();
        RazorpayApiException lastFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                JsonNode result = sendOnce(method, path, body);
                circuitBreaker.recordSuccess();
                return result;
            } catch (RazorpayApiException ex) {
                // A real, well-formed error response from Razorpay itself, or a 503 this class
                // itself synthesized for a raw network failure (see #sendOnce). 4xx is a
                // client-side problem (bad request, auth failure) that will fail identically on
                // retry; only >=500 (Razorpay's own side having a bad moment, or our own network
                // failure) is worth another attempt.
                if (ex.getStatusCode() < 500) {
                    circuitBreaker.recordSuccess(); // a real response, even an error one, is not an outage signal
                    throw ex;
                }
                lastFailure = ex;
            }
            circuitBreaker.recordFailure();
            if (attempt < MAX_ATTEMPTS) {
                sleepBeforeRetry(attempt);
            }
        }
        throw lastFailure;
    }

    private void sleepBeforeRetry(int attempt) {
        try {
            Thread.sleep(INITIAL_BACKOFF.multipliedBy(1L << (attempt - 1)).toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Razorpay API retry backoff interrupted", ex);
        }
    }

    private JsonNode sendOnce(String method, String path, Map<String, Object> body) {
        try {
            String credentials = Base64.getEncoder().encodeToString(
                    (properties.getKeyId() + ":" + properties.getKeySecret()).getBytes(StandardCharsets.UTF_8));
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + credentials);
            // GET (body == null, used by #listPayments) carries no request body and no
            // Content-Type header; every other call here is a POST with a real JSON body.
            if (body == null) {
                requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                requestBuilder.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
            }
            HttpRequest request = requestBuilder.build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RazorpayApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            // A connection drop, a reset, a DNS blip -- transient by nature, distinct from a real
            // HTTP error response. Synthesized as a 503 (a real HTTP code Razorpay itself would
            // plausibly return for "try again"), not a separate exception type, specifically so it
            // retries the same way a real 5xx from Razorpay's own side does in #send.
            throw new RazorpayApiException(503, "Razorpay call failed: network error - " + ex.getMessage());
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
