package com.holos.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.events.OutboxEvent;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * POSTs one signed webhook delivery — the same "plain {@code java.net.http.HttpClient}, no vendor
 * SDK" shape every outbound HTTP client in this codebase already follows. Signing is
 * HMAC-SHA256 over the raw JSON body, hex-encoded into an {@code X-Holos-Signature} header — the
 * same well-known pattern Stripe/GitHub/Twilio all use for their own outbound webhooks, so a
 * receiving Make/n8n scenario (or a tenant's own endpoint) can verify a delivery genuinely came
 * from this codebase and was not tampered with in transit, without this codebase inventing its own
 * verification scheme.
 */
@Component
public class WebhookDeliveryClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WebhookDeliveryClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** Builds the delivery body from the outbox event's own fields, parsing {@code payloadJson}
     * back into a nested object rather than leaving it double-encoded as a string within a
     * string. */
    public String buildBody(OutboxEvent event) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("eventId", event.getEventId());
        body.put("type", event.getType());
        body.put("aggregateId", event.getAggregateId());
        body.put("tenantId", event.getTenantId());
        body.put("occurredAt", event.getOccurredAt().toString());
        body.set("payload", parsePayload(event.getPayloadJson()));
        return body.toString();
    }

    /** Throws on any non-2xx response or transport failure — the caller (the relay) is
     * responsible for turning that into a retry, the same "the client reports success or failure
     * honestly, the caller decides what to do about it" split every other provider client in this
     * codebase already follows. */
    public void deliver(String targetUrl, String body, String secret) {
        String signature = sign(body, secret);
        HttpRequest request = HttpRequest.newBuilder(URI.create(targetUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("X-Holos-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            // The target's reply body is never read, only its status, so it is discarded rather than buffered.
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new WebhookDeliveryException("Webhook target returned HTTP " + response.statusCode());
            }
        } catch (IOException ex) {
            throw new WebhookDeliveryException("Unable to reach webhook target: " + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new WebhookDeliveryException("Webhook delivery interrupted");
        }
    }

    private JsonNode parsePayload(String payloadJson) {
        try {
            return objectMapper.readTree(payloadJson);
        } catch (IOException ex) {
            return objectMapper.createObjectNode();
        }
    }

    private String sign(String body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign webhook delivery", ex);
        }
    }
}
