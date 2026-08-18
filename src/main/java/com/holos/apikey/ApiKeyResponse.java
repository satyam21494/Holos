package com.holos.apikey;

import java.time.Instant;

public record ApiKeyResponse(
        Long id,
        String label,
        String keyPrefix,
        Instant createdAt,
        Instant lastUsedAt,
        Instant revokedAt
) {

    public static ApiKeyResponse from(ApiKey key) {
        return new ApiKeyResponse(
                key.getId(), key.getLabel(), key.getKeyPrefix(),
                key.getCreatedAt(), key.getLastUsedAt(), key.getRevokedAt()
        );
    }
}
