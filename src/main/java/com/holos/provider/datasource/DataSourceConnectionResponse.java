package com.holos.provider.datasource;

import java.time.Instant;

public record DataSourceConnectionResponse(
        String name,
        DataSourceProvider provider,
        String maskedAccessToken,
        String apiDomain,
        boolean readOnly,
        boolean enabled,
        Instant createdAt,
        Instant rotatedAt,
        String rotatedBy
) {
    public static DataSourceConnectionResponse from(DataSourceConnection connection) {
        return new DataSourceConnectionResponse(connection.getName(), connection.getProvider(),
                mask(connection.getAccessToken()), connection.getApiDomain(), connection.isReadOnly(),
                connection.isEnabled(), connection.getCreatedAt(),
                connection.getRotatedAt(), connection.getRotatedBy());
    }
    private static String mask(String token) {
        if (token == null || token.length() <= 4) return "****";
        return "*".repeat(token.length() - 4) + token.substring(token.length() - 4);
    }
}
