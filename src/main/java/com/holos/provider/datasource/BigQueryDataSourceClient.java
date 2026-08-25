package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class BigQueryDataSourceClient extends HttpDataSourceClientSupport {
    private static final String BASE_URL = "https://bigquery.googleapis.com";
    @Autowired public BigQueryDataSourceClient(ObjectMapper mapper) { this(mapper, null); }
    BigQueryDataSourceClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public DataSourceProvider provider() { return DataSourceProvider.BIGQUERY; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        String projectId = connection.getSecondaryCredential();
        var response = send("POST", baseUrl(connection, BASE_URL) + "/bigquery/v2/projects/" + encode(projectId) + "/queries",
                Map.of("query", request.query(), "useLegacySql", false, "maxResults", request.effectiveLimit()), bearer(connection.getAccessToken()));
        List<String> fields = new ArrayList<>();
        response.path("schema").path("fields").forEach(field -> fields.add(field.path("name").asText()));
        List<Map<String, Object>> rows = new ArrayList<>();
        response.path("rows").forEach(rowNode -> {
            if (rows.size() >= request.effectiveLimit()) return;
            Map<String, Object> row = new LinkedHashMap<>();
            var values = rowNode.path("f");
            for (int i = 0; i < fields.size(); i++) row.put(fields.get(i), i < values.size() ? values.get(i).path("v").asText() : null);
            rows.add(row);
        });
        return result(connection, rows, request.effectiveLimit());
    }
}
