package com.holos.provider.telephony;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Plivo's real Subaccount resource ({@code POST /v1/Account/{auth_id}/Subaccount/}), confirmed
 * directly against Plivo's own docs (plivo.com/docs/account/api/subaccount/create-a-subaccount):
 * HTTP Basic Auth with the platform's own master {@code auth_id}/{@code auth_token}
 * ({@link AgentProperties.Plivo}) — never a tenant's own credentials, there are none yet at the
 * point a subaccount is being created for a tenant that has none — a JSON body of
 * {@code {"name": ..., "enabled": true}}, and a response carrying the new subaccount's own
 * {@code auth_id}/{@code auth_token} immediately, the same shape
 * {@code HttpTwilioSubaccountClient} follows for Twilio's equivalent resource.
 */
@Component
public class HttpPlivoSubaccountClient implements PlivoSubaccountClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpPlivoSubaccountClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, properties.getVoice().getPlivo().getBaseUrl());
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Plivo API, the same discipline every other HTTP client in this codebase follows. */
    HttpPlivoSubaccountClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public PlivoSubaccount createSubaccount(String name) {
        AgentProperties.Plivo master = properties.getVoice().getPlivo();
        String endpoint = baseUrl + "/v1/Account/" + master.getAuthId() + "/Subaccount/";
        String body = "{\"name\":" + quote(name) + ",\"enabled\":true}";
        String credentials = Base64.getEncoder().encodeToString(
                (master.getAuthId() + ":" + master.getAuthToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TelephonySubaccountApiException(
                        response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            JsonNode json = objectMapper.readTree(response.body());
            return new PlivoSubaccount(
                    json.path("auth_id").asText(),
                    json.path("auth_token").asText(),
                    name
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Plivo Subaccount API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Plivo Subaccount API call interrupted", ex);
        }
    }

    private String quote(String value) {
        return objectMapper.valueToTree(value == null ? "" : value).toString();
    }

    private String errorMessage(int statusCode, String body) {
        // Plivo's error-response field name is not confirmed against their docs (unlike the
        // success-response "auth_id"/"auth_token" shape above, which is) -- "error" is Plivo's
        // documented convention on other endpoints, but falls back to a generic message rather
        // than risk asserting a shape that was never actually verified for this resource.
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("error").asText("");
            if (!message.isBlank()) {
                return "Plivo subaccount creation failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Plivo subaccount creation failed with HTTP " + statusCode;
    }
}
