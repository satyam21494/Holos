package com.holos.provider.datasource;

import java.util.Map;

public record DataSourceQueryRequest(
        String resource,
        String query,
        Map<String, Object> filters,
        Integer limit
) {
    public int effectiveLimit() {
        if (limit == null) return 100;
        if (limit < 1 || limit > 1000) throw new IllegalArgumentException("limit must be between 1 and 1000");
        return limit;
    }
}
