package com.holos.telephony;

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
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * The same "plain HTTP client over a vendor SDK" shape every other provider client in this
 * codebase already uses (Twilio, ClickHouse) — no Exotel SDK dependency, just
 * {@code java.net.http.HttpClient} against Exotel's documented REST contract.
 *
 * <p>Exotel's number-search API exposes no filter for TRAI series (1600 vs 140) directly — the
 * {@code Contains} substring parameter against the number's own digits is the only mechanism
 * available, per Exotel's published API reference. See {@link PhoneNumberSeries#getSearchPrefix()}.
 */
@Component
public class HttpExotelPhoneNumberClient implements ExotelPhoneNumberClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpExotelPhoneNumberClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Exotel API, the same discipline {@code HttpTwilioOutboundCallClient} already uses. */
    HttpExotelPhoneNumberClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrlOverride) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public List<ExotelAvailableNumber> searchAvailable(String searchPrefix) {
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        String endpoint = "%s/v2_beta/Accounts/%s/AvailablePhoneNumbers/IN/Landline?Contains=%s"
                .formatted(resolveBaseUrl(exotel), exotel.getAccountSid(), encode(searchPrefix));

        JsonNode json = send(HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", basicAuth(exotel))
                .GET());

        List<ExotelAvailableNumber> numbers = new ArrayList<>();
        for (JsonNode entry : json.path("available_phone_numbers")) {
            numbers.add(new ExotelAvailableNumber(
                    entry.path("phone_number").asText(),
                    entry.path("friendly_name").asText("")
            ));
        }
        return numbers;
    }

    @Override
    public ExotelPurchasedNumber purchase(String phoneNumber, String friendlyName) {
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        String endpoint = "%s/v2_beta/Accounts/%s/IncomingPhoneNumbers"
                .formatted(resolveBaseUrl(exotel), exotel.getAccountSid());
        String form = "PhoneNumber=%s&FriendlyName=%s".formatted(encode(phoneNumber), encode(friendlyName));

        JsonNode json = send(HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", basicAuth(exotel))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)));

        return new ExotelPurchasedNumber(
                json.path("sid").asText(),
                json.path("phone_number").asText(),
                json.path("friendly_name").asText("")
        );
    }

    private JsonNode send(HttpRequest.Builder requestBuilder) {
        try {
            HttpResponse<String> response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ExotelApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Exotel API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Exotel API call interrupted", ex);
        }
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
            String message = json.path("message").asText("");
            if (!message.isBlank()) {
                return "Exotel number provisioning failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Exotel number provisioning failed with HTTP " + statusCode;
    }
}
