package com.holos.provider.plivo;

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
import java.util.StringJoiner;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class HttpPlivoPhoneNumberClient implements PlivoPhoneNumberClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HttpPlivoPhoneNumberClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties.getVoice().getPlivo().getBaseUrl());
    }

    HttpPlivoPhoneNumberClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public List<PlivoAvailableNumber> search(PlivoCredentials credentials, PlivoNumberSearchRequest request) {
        StringBuilder endpoint = new StringBuilder(baseUrl + "/v1/Account/" + path(credentials.authId()) + "/PhoneNumber/");
        StringJoiner query = new StringJoiner("&");
        add(query, "country_iso", request.countryIso());
        add(query, "type", request.type() == null ? null : request.type().apiValue());
        add(query, "pattern", request.pattern());
        add(query, "npanxx", request.npanxx());
        add(query, "local_calling_area", request.localCallingArea());
        add(query, "region", request.region());
        add(query, "city", request.city());
        add(query, "services", request.services());
        add(query, "limit", String.valueOf(request.limit()));
        add(query, "offset", String.valueOf(request.offset()));
        if (query.length() > 0) endpoint.append('?').append(query);
        JsonNode root = request(credentials, HttpRequest.newBuilder(URI.create(endpoint.toString()))
                .GET().build(), "number search");
        List<PlivoAvailableNumber> result = new ArrayList<>();
        for (JsonNode node : root.path("objects")) {
            result.add(new PlivoAvailableNumber(
                    node.path("number").asText(),
                    parseType(node.path("type").asText()),
                    node.path("country_iso").asText(),
                    node.path("city").asText(null),
                    node.path("region").asText(null),
                    values(node.path("services"))));
        }
        return result;
    }

    @Override
    public PlivoPurchasedNumber purchase(PlivoCredentials credentials, String number, String alias, String appId) {
        var body = objectMapper.createObjectNode();
        if (alias != null && !alias.isBlank()) body.put("alias", alias);
        if (appId != null && !appId.isBlank()) body.put("app_id", appId);
        JsonNode root = request(credentials, HttpRequest.newBuilder(URI.create(
                        baseUrl + "/v1/Account/" + path(credentials.authId()) + "/PhoneNumber/" + path(number) + "/"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), "number purchase");
        return new PlivoPurchasedNumber(number, root.path("alias").asText(alias),
                root.path("number").asText(number), root.path("message").asText("Number purchased."));
    }

    @Override
    public void release(PlivoCredentials credentials, String number) {
        request(credentials, HttpRequest.newBuilder(URI.create(
                        baseUrl + "/v1/Account/" + path(credentials.authId()) + "/Number/" + path(number) + "/"))
                .DELETE().build(), "number release");
    }

    private JsonNode request(PlivoCredentials credentials, HttpRequest request, String operation) {
        credentials.requireConfigured();
        try {
            HttpResponse<String> response = httpClient.send(withAuth(request, credentials),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new PlivoApiException(response.statusCode(), "Plivo " + operation + " failed with HTTP " + response.statusCode());
            }
            return response.body().isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(response.body());
        } catch (IOException exception) {
            throw new PlivoApiException("Unable to call Plivo for " + operation + ".", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PlivoApiException("Plivo " + operation + " was interrupted.", exception);
        }
    }

    private HttpRequest withAuth(HttpRequest request, PlivoCredentials credentials) {
        String token = Base64.getEncoder().encodeToString((credentials.authId() + ":" + credentials.authToken())
                .getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder builder = HttpRequest.newBuilder(request.uri()).timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + token).header("Accept", "application/json");
        request.headers().map().forEach((name, values) -> values.forEach(value -> builder.header(name, value)));
        return builder.method(request.method(), request.bodyPublisher().orElse(HttpRequest.BodyPublishers.noBody())).build();
    }

    private void add(StringJoiner query, String key, String value) {
        if (value != null && !value.isBlank()) query.add(key + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    private String path(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private PlivoNumberType parseType(String value) {
        for (PlivoNumberType type : PlivoNumberType.values()) if (type.apiValue().equalsIgnoreCase(value)) return type;
        return PlivoNumberType.LOCAL;
    }

    private List<String> values(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node.isArray()) node.forEach(value -> values.add(value.asText()));
        else if (node.isTextual()) values.add(node.asText());
        return List.copyOf(values);
    }
}
