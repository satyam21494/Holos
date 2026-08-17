package com.holos.provider.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.StringJoiner;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Exotel's Send SMS API (the India leg of {@link MarketRoutedSmsProviderPort}) —
 * {@code POST /v1/Accounts/{sid}/Sms/send.json}, the same plain
 * {@code java.net.http.HttpClient} shape and account credentials
 * ({@code agent.voice.exotel.api-key}/{@code api-token}/{@code account-sid}/{@code subdomain})
 * {@code HttpExotelPhoneNumberClient} already established, since this is the same Exotel account,
 * not a separate product.
 *
 * <p>India requires a commercial SMS sender id to be linked to a DLT (Distributed Ledger
 * Technology)-registered template — per Exotel's own API reference, "The Sender ID (From) should
 * be linked with the SMS template as registered on DLT portal." {@code DltEntityId} and
 * {@code DltTemplateId} are sent only when both are configured non-blank; omitting them here would
 * either fabricate values this codebase has no way to know, or silently send a message likely to
 * be rejected by the carrier without giving the operator the option to configure real ones.
 */
@Component
public class ExotelSmsClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public ExotelSmsClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Exotel API, the same discipline {@code HttpExotelPhoneNumberClient} already uses. */
    ExotelSmsClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrlOverride) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(SmsMessage message) {
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        String endpoint = "%s/v1/Accounts/%s/Sms/send.json"
                .formatted(resolveBaseUrl(exotel), exotel.getAccountSid());
        String form = formBody(exotel, message);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", basicAuth(exotel))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new SmsApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Exotel SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Exotel SMS API call interrupted", ex);
        }
    }

    private String formBody(AgentProperties.Exotel exotel, SmsMessage message) {
        StringJoiner form = new StringJoiner("&");
        form.add("From=" + encode(exotel.getSmsSenderId()));
        form.add("To=" + encode(message.toPhoneNumber()));
        form.add("Body=" + encode(message.body()));
        if (!exotel.getSmsDltEntityId().isBlank() && !exotel.getSmsDltTemplateId().isBlank()) {
            form.add("DltEntityId=" + encode(exotel.getSmsDltEntityId()));
            form.add("DltTemplateId=" + encode(exotel.getSmsDltTemplateId()));
        }
        return form.toString();
    }

    private String resolveBaseUrl(AgentProperties.Exotel exotel) {
        return baseUrl != null ? baseUrl : "https://" + exotel.getSubdomain();
    }

    private String basicAuth(AgentProperties.Exotel exotel) {
        String credentials = Base64.getEncoder().encodeToString(
                (exotel.getApiKey() + ":" + exotel.getApiToken()).getBytes(StandardCharsets.UTF_8));
        return "Basic " + credentials;
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("RestException").path("Message").asText("");
            if (!message.isBlank()) {
                return "Exotel SMS send failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Exotel SMS send failed with HTTP " + statusCode;
    }
}
