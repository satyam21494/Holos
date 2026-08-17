package com.holos.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

@Component
public class HttpTwilioOutboundCallClient implements TwilioOutboundCallClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpTwilioOutboundCallClient(ObjectMapper objectMapper) {
        this(objectMapper, "https://api.twilio.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Twilio API, the same "test the wire contract, not a reimplementation" discipline every
     * other HTTP client in this codebase already follows. */
    HttpTwilioOutboundCallClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public TwilioOutboundCallResult createCall(TwilioOutboundCallCommand command) {
        String endpoint = (baseUrl + "/2010-04-01/Accounts/%s/Calls.json")
                .formatted(command.accountSid());
        String form = formBody(command);
        String credentials = Base64.getEncoder().encodeToString(
                (command.accountSid() + ":" + command.authToken()).getBytes(StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TwilioApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            JsonNode json = objectMapper.readTree(response.body());
            return new TwilioOutboundCallResult(
                    json.path("sid").asText(),
                    json.path("status").asText("queued")
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Twilio API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio API call interrupted", ex);
        }
    }

    @Override
    public void updateCall(TwilioCallUpdateCommand command) {
        String endpoint = (baseUrl + "/2010-04-01/Accounts/%s/Calls/%s.json")
                .formatted(command.accountSid(), command.callSid());
        String form = "Url=%s&Method=POST".formatted(encode(command.twimlUrl()));
        String credentials = Base64.getEncoder().encodeToString(
                (command.accountSid() + ":" + command.authToken()).getBytes(StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TwilioApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Twilio API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio API call interrupted", ex);
        }
    }

    private String formBody(TwilioOutboundCallCommand command) {
        return "To=%s&From=%s&Url=%s&Method=POST&StatusCallback=%s&StatusCallbackMethod=POST"
                .formatted(
                        encode(command.toNumber()),
                        encode(command.fromNumber()),
                        encode(command.webhookUrl()),
                        encode(command.statusCallbackUrl())
                );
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
                        ? "Twilio call creation failed: " + message
                        : "Twilio call creation failed: " + message + " (Twilio code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs or API output.
        }
        return "Twilio call creation failed with HTTP " + statusCode;
    }
}
