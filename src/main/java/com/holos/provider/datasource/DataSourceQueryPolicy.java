package com.holos.provider.datasource;

import java.util.Locale;

public final class DataSourceQueryPolicy {
    private DataSourceQueryPolicy() { }

    public static void validate(DataSourceConnection connection, DataSourceQueryRequest request) {
        request.effectiveLimit();
        if (request.resource() == null || request.resource().isBlank()) {
            throw new IllegalArgumentException("resource is required");
        }
        if (connection.getProvider() == DataSourceProvider.POSTGRESQL || connection.getProvider() == DataSourceProvider.BIGQUERY) {
            String query = request.query();
            if (query == null || query.isBlank()) throw new IllegalArgumentException("query is required for SQL data sources");
            String normalized = query.trim().toLowerCase(Locale.ROOT);
            if (!(normalized.startsWith("select ") || normalized.startsWith("select\n")
                    || normalized.startsWith("with ") || normalized.startsWith("with\n"))) {
                throw new IllegalArgumentException("only read-only SELECT/WITH queries are allowed");
            }
            if (normalized.contains(";")) throw new IllegalArgumentException("multiple SQL statements are not allowed");
        }
    }
}
