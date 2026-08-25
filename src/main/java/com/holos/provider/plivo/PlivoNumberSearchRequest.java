package com.holos.provider.plivo;

public record PlivoNumberSearchRequest(
        String countryIso,
        PlivoNumberType type,
        String pattern,
        String npanxx,
        String localCallingArea,
        String region,
        String city,
        String services,
        int limit,
        int offset
) {
    public PlivoNumberSearchRequest {
        limit = Math.max(1, Math.min(limit <= 0 ? 20 : limit, 100));
        offset = Math.max(0, offset);
    }
}
