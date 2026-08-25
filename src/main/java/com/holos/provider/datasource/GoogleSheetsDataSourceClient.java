package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class GoogleSheetsDataSourceClient extends HttpDataSourceClientSupport {
    private static final String BASE_URL = "https://sheets.googleapis.com";
    @Autowired public GoogleSheetsDataSourceClient(ObjectMapper mapper) { this(mapper, null); }
    GoogleSheetsDataSourceClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public DataSourceProvider provider() { return DataSourceProvider.GOOGLE_SHEETS; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        String range = request.query() == null || request.query().isBlank() ? "Sheet1" : request.query();
        var response = send("GET", baseUrl(connection, BASE_URL) + "/v4/spreadsheets/" + encode(request.resource())
                + "/values/" + encode(range), null, bearer(connection.getAccessToken()));
        JsonNode values = response.path("values");
        List<Map<String, Object>> rows = new ArrayList<>();
        if (values.isArray() && values.size() > 0) {
            List<String> headers = new ArrayList<>();
            values.get(0).forEach(value -> headers.add(value.asText()));
            for (int i = 1; i < values.size() && rows.size() < request.effectiveLimit(); i++) {
                Map<String, Object> row = new LinkedHashMap<>();
                JsonNode valuesRow = values.get(i);
                for (int j = 0; j < headers.size(); j++) row.put(headers.get(j), j < valuesRow.size() ? valuesRow.get(j).asText() : null);
                rows.add(row);
            }
        }
        return result(connection, rows, request.effectiveLimit());
    }
}
