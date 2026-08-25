package com.holos.provider.datasource;

import java.util.List;
import java.util.Map;

public record DataSourceQueryResult(
        String connectionName,
        DataSourceProvider provider,
        List<Map<String, Object>> rows,
        boolean truncated,
        String message
) {
    public static DataSourceQueryResult mock(DataSourceConnection connection) {
        return new DataSourceQueryResult(connection.getName(), connection.getProvider(), List.of(), false,
                "Data-source routing is in mock mode; enable agent.provider.datasource=tenant-routed for live reads.");
    }
}
