package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class MongoDataSourceClient extends HttpDataSourceClientSupport {
    @Autowired public MongoDataSourceClient(ObjectMapper mapper) { this(mapper, null); }
    MongoDataSourceClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public DataSourceProvider provider() { return DataSourceProvider.MONGODB; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        Map<String, Object> config = config(connection.getConfigurationJson());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dataSource", config.getOrDefault("dataSource", "Cluster0"));
        body.put("database", config.get("database"));
        body.put("collection", request.resource());
        body.put("filter", request.filters() == null ? Map.of() : request.filters());
        body.put("limit", request.effectiveLimit());
        var response = send("POST", baseUrl(connection, "https://data.mongodb-api.com/app") + "/endpoint/data/v1/action/find",
                body, Map.of("api-key", connection.getAccessToken(), "Accept", "application/json"));
        return result(connection, objectRows(response.path("documents"), request.effectiveLimit()), request.effectiveLimit());
    }
    private Map<String, Object> config(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try { return mapper.readValue(json, Map.class); }
        catch (IOException exception) { throw new IllegalArgumentException("configurationJson must be valid JSON", exception); }
    }
}
