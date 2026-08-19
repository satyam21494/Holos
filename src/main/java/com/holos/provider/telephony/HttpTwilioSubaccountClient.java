package com.holos.provider.telephony;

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
 * Twilio's real Accounts resource ({@code POST /2010-04-01/Accounts.json}) -- the same plain
 * {@code java.net.http.HttpClient} shape every other Twilio client in this codebase already uses
 * ({@code HttpTwilioOutboundCallClient}, {@code TwilioSmsClient}), with one deliberate difference:
 * this one authenticates as the <b>platform's own master account</b>
 * ({@code AgentProperties.Voice.Twilio}), never a tenant's own credentials -- there are none yet
 * at the point a subaccount is being created for a tenant that has none.
 *
 * <p>Twilio's response includes the new subaccount's own {@code sid}/{@code auth_token}
 * immediately; no separate "fetch the auth token" call is needed or possible after the fact
 * (Twilio does not expose an existing subaccount's auth token via a later GET).
 */
@Component
public class HttpTwilioSubaccountClient implements TwilioSubaccountClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpTwilioSubaccountClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, "https://api.twilio.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Twilio API, the same discipline every other HTTP client in this codebase follows. */
    HttpTwilioSubaccountClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public TwilioSubaccount createSubaccount(String friendlyName) {
        AgentProperties.Twilio master = properties.getVoice().getTwilio();
        String endpoint = baseUrl + "/2010-04-01/Accounts.json";
        String form = "FriendlyName=" + encode(friendlyName);
        String credentials = Base64.getEncoder().encodeToString(
                (master.getAccountSid() + ":" + master.getAuthToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TelephonySubaccountApiException(
                        response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            JsonNode json = objectMapper.readTree(response.body());
            return new TwilioSubaccount(
                    json.path("sid").asText(),
                    json.path("auth_token").asText(),
                    json.path("friendly_name").asText(friendlyName)
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Twilio Accounts API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio Accounts API call interrupted", ex);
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
                        ? "Twilio subaccount creation failed: " + message
                        : "Twilio subaccount creation failed: " + message + " (Twilio code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Twilio subaccount creation failed with HTTP " + statusCode;
    }
}
