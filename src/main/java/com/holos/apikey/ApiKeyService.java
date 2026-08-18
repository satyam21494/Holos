package com.holos.apikey;

import jakarta.persistence.EntityNotFoundException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApiKeyService {

    private static final String KEY_PREFIX = "hlk_";
    private static final int SECRET_BYTES = 24;

    private final ApiKeyRepository repository;
    private final SecureRandom random = new SecureRandom();

    public ApiKeyService(ApiKeyRepository repository) {
        this.repository = repository;
    }

    /**
     * Issues a brand new key and returns the only response that will ever carry its plaintext
     * value — the same "shown exactly once" discipline {@code WebhookSubscriptionService} already
     * established for signing secrets.
     */
    @Transactional
    public IssuedApiKey issue(String tenantId, String label) {
        byte[] secretBytes = new byte[SECRET_BYTES];
        random.nextBytes(secretBytes);
        String plaintext = KEY_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(secretBytes);

        ApiKey key = new ApiKey(tenantId, label, keyPrefixOf(plaintext), ApiKeyHasher.sha256Hex(plaintext));
        ApiKey saved = repository.save(key);
        return new IssuedApiKey(plaintext, ApiKeyResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> list(String tenantId) {
        return repository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(ApiKeyResponse::from)
                .toList();
    }

    @Transactional
    public void revoke(String tenantId, Long keyId) {
        ApiKey key = repository.findByIdAndTenantId(keyId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No API key " + keyId + " for tenant: " + tenantId));
        key.revoke();
    }

    private String keyPrefixOf(String plaintext) {
        return plaintext.substring(0, Math.min(plaintext.length(), 12));
    }
}
