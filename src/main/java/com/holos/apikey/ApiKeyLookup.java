package com.holos.apikey;

import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one thing {@code com.holos.security.ServiceApiKeyAuthenticationFilter} needs from this
 * package: resolve a presented plaintext key to a tenant, without the filter ever touching hashing
 * or the repository directly.
 */
@Component
public class ApiKeyLookup {

    private final ApiKeyRepository repository;

    public ApiKeyLookup(ApiKeyRepository repository) {
        this.repository = repository;
    }

    /** Returns the owning tenant id for an active (non-revoked) key, marking it used just now. */
    @Transactional
    public Optional<String> resolveTenantId(String plaintextKey) {
        String hashed = ApiKeyHasher.sha256Hex(plaintextKey);
        return repository.findByHashedKeyAndRevokedAtIsNull(hashed).map(key -> {
            key.markUsedNow();
            return key.getTenantId();
        });
    }
}
