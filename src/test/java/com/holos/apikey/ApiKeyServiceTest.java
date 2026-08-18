package com.holos.apikey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ApiKeyServiceTest {

    @Autowired
    private ApiKeyService apiKeyService;

    @Autowired
    private ApiKeyLookup apiKeyLookup;

    @Test
    void issuedKeyResolvesBackToItsOwningTenant() {
        IssuedApiKey issued = apiKeyService.issue("apikey-svc-issue", "test key");

        assertThat(issued.apiKey()).startsWith("hlk_");
        assertThat(issued.metadata().keyPrefix()).isEqualTo(issued.apiKey().substring(0, 12));
        assertThat(apiKeyLookup.resolveTenantId(issued.apiKey())).contains("apikey-svc-issue");
    }

    @Test
    void listReturnsEveryKeyForATenantNewestFirst() {
        apiKeyService.issue("apikey-svc-list", "first");
        apiKeyService.issue("apikey-svc-list", "second");

        List<ApiKeyResponse> keys = apiKeyService.list("apikey-svc-list");

        assertThat(keys).hasSize(2);
        assertThat(keys.get(0).label()).isEqualTo("second");
    }

    @Test
    void revokedKeyNoLongerResolves() {
        IssuedApiKey issued = apiKeyService.issue("apikey-svc-revoke", "revoke me");

        apiKeyService.revoke("apikey-svc-revoke", issued.metadata().id());

        assertThat(apiKeyLookup.resolveTenantId(issued.apiKey())).isEmpty();
    }

    @Test
    void revokingAnotherTenantsKeyIsRejected() {
        IssuedApiKey issued = apiKeyService.issue("apikey-svc-owner", "owned");

        assertThatThrownBy(() -> apiKeyService.revoke("apikey-svc-someone-else", issued.metadata().id()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void anUnknownKeyDoesNotResolve() {
        assertThat(apiKeyLookup.resolveTenantId("hlk_not-a-real-key")).isEmpty();
    }
}
