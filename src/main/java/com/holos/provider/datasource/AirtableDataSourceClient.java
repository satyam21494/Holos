package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AirtableDataSourceClient extends HttpDataSourceClientSupport {
    private static final String BASE_URL = "https://api.airtable.com";
    @Autowired public AirtableDataSourceClient(ObjectMapper mapper) { this(mapper, null); }
    AirtableDataSourceClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public DataSourceProvider provider() { return DataSourceProvider.AIRTABLE; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        String endpoint = baseUrl(connection, BASE_URL) + "/v0/" + request.resource() + "?maxRecords=" + request.effectiveLimit();
        var response = send("GET", endpoint, null, bearer(connection.getAccessToken()));
        return result(connection, objectRows(response.path("records"), request.effectiveLimit()), request.effectiveLimit());
    }
}
