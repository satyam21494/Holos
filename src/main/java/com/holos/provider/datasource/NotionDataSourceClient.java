package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class NotionDataSourceClient extends HttpDataSourceClientSupport {
    private static final String BASE_URL = "https://api.notion.com";
    @Autowired public NotionDataSourceClient(ObjectMapper mapper) { this(mapper, null); }
    NotionDataSourceClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public DataSourceProvider provider() { return DataSourceProvider.NOTION; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page_size", request.effectiveLimit());
        if (request.filters() != null && !request.filters().isEmpty()) body.put("filter", request.filters());
        var response = send("POST", baseUrl(connection, BASE_URL) + "/v1/databases/" + encode(request.resource()) + "/query",
                body, Map.of("Authorization", "Bearer " + connection.getAccessToken(), "Notion-Version", "2022-06-28"));
        return result(connection, objectRows(response.path("results"), request.effectiveLimit()), request.effectiveLimit());
    }
}
