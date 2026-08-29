package com.holos.provider.calendar;

import java.time.Instant;

public record CalendarConnectionResponse(
        CalendarProvider provider,
        String maskedAccessToken,
        String resource,
        String apiDomain,
        boolean enabled,
        Instant createdAt,
        Instant rotatedAt,
        String rotatedBy
) {
    public static CalendarConnectionResponse from(CalendarConnection connection) {
        return new CalendarConnectionResponse(
                connection.getProvider(), mask(connection.getAccessToken()),
                connection.getSecondaryCredential(), connection.getApiDomain(),
                connection.isEnabled(), connection.getCreatedAt(),
                connection.getRotatedAt(), connection.getRotatedBy());
    }

    private static String mask(String token) {
        if (token == null || token.length() <= 4) return "****";
        return "*".repeat(token.length() - 4) + token.substring(token.length() - 4);
    }
}
