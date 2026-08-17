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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Twilio's Messages resource (the Global SMS leg of {@link MarketRoutedSmsProviderPort}) — the
 * same plain {@code java.net.http.HttpClient} shape every other Twilio client in this codebase
 * already uses ({@code HttpTwilioOutboundCallClient}), reusing the same account credentials
 * ({@code agent.voice.twilio.account-sid}/{@code auth-token}/{@code from-number}) since sending an
 * SMS from a Twilio number needs nothing beyond what's already configured for outbound calls.
 */
@Component
public class TwilioSmsClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public TwilioSmsClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, "https://api.twilio.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Twilio API, the same discipline every other HTTP client in this codebase follows. */
    TwilioSmsClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(SmsMessage message) {
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        String endpoint = (baseUrl + "/2010-04-01/Accounts/%s/Messages.json").formatted(twilio.getAccountSid());
        String form = "To=%s&From=%s&Body=%s".formatted(
                encode(message.toPhoneNumber()), encode(twilio.getFromNumber()), encode(message.body()));
        String credentials = Base64.getEncoder().encodeToString(
                (twilio.getAccountSid() + ":" + twilio.getAuthToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new SmsApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Twilio SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio SMS API call interrupted", ex);
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("message").asText("");
            String code = json.path("code").asText("");
            if (!message.isBlank()) {
                return code.isBlank()
                        ? "Twilio SMS send failed: " + message
                        : "Twilio SMS send failed: " + message + " (Twilio code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Twilio SMS send failed with HTTP " + statusCode;
    }
}
