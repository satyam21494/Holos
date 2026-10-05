package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

abstract class HttpDataSourceClientSupport implements DataSourceClient {
    protected final ObjectMapper mapper;
    protected final HttpClient httpClient;
    private final String baseUrlOverride;
    protected HttpDataSourceClientSupport(ObjectMapper mapper, String baseUrlOverride) {
        this.mapper = mapper; this.baseUrlOverride = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }
    protected String baseUrl(DataSourceConnection connection, String fallback) {
        String configured = baseUrlOverride != null ? baseUrlOverride : connection.getApiDomain();
        String result = configured == null || configured.isBlank() ? fallback : configured;
        return result.endsWith("/") ? result.substring(0, result.length() - 1) : result;
    }
    protected JsonNode send(String method, String endpoint, Object body, Map<String, String> headers) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(20));
            headers.forEach(builder::header);
            if (body == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
            else builder.method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .header("Content-Type", "application/json");
            HttpResponse<String> response = httpClient.send(builder.build(), com.holos.net.BoundedBody.ofString(com.holos.net.BoundedBody.API_LIMIT_BYTES));
            if (response.statusCode() < 200 || response.statusCode() >= 300)
                throw new IllegalStateException("Data-source provider request failed with HTTP " + response.statusCode());
            return response.body().isBlank() ? mapper.createObjectNode() : mapper.readTree(response.body());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to call data-source provider", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Data-source provider request interrupted", exception);
        }
    }
    protected Map<String, String> bearer(String token) {
        return Map.of("Authorization", "Bearer " + token, "Accept", "application/json");
    }
    protected DataSourceQueryResult result(DataSourceConnection connection, List<Map<String, Object>> rows, int limit) {
        return new DataSourceQueryResult(connection.getName(), connection.getProvider(), List.copyOf(rows), rows.size() >= limit,
                "Read completed.");
    }
    protected List<Map<String, Object>> objectRows(JsonNode values, int limit) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if (!values.isArray()) return rows;
        for (JsonNode value : values) {
            if (rows.size() >= limit) break;
            if (value.isObject()) {
                Map<String, Object> row = new LinkedHashMap<>();
                value.fields().forEachRemaining(entry -> row.put(entry.getKey(), mapper.convertValue(entry.getValue(), Object.class)));
                rows.add(row);
            }
        }
        return rows;
    }
    protected String encode(String value) { return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8); }
}
