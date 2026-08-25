package com.holos.provider.datasource;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.DriverManager;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class PostgresDataSourceClient implements DataSourceClient {
    @Autowired public PostgresDataSourceClient(ObjectMapper ignored) { }
    @Override public DataSourceProvider provider() { return DataSourceProvider.POSTGRESQL; }
    @Override public DataSourceQueryResult query(DataSourceConnection connection, DataSourceQueryRequest request) {
        try (var db = DriverManager.getConnection(connection.getApiDomain(), connection.getSecondaryCredential(), connection.getAccessToken());
             var statement = db.prepareStatement(request.query())) {
            statement.setMaxRows(request.effectiveLimit());
            try (var results = statement.executeQuery()) {
                ResultSetMetaData metadata = results.getMetaData();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (results.next() && rows.size() < request.effectiveLimit()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= metadata.getColumnCount(); i++) row.put(metadata.getColumnLabel(i), results.getObject(i));
                    rows.add(row);
                }
                return new DataSourceQueryResult(connection.getName(), connection.getProvider(), rows,
                        rows.size() >= request.effectiveLimit(), "Read completed.");
            }
        } catch (java.sql.SQLException exception) {
            throw new IllegalStateException("Unable to query PostgreSQL data source", exception);
        }
    }
}
