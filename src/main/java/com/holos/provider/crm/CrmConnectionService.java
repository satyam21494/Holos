package com.holos.provider.crm;

import com.holos.security.AuthenticatedActor;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrmConnectionService {

    private final CrmConnectionRepository repository;
    private com.holos.integrationsconsole.IntegrationSafety integrationSafety;

    @org.springframework.beans.factory.annotation.Autowired
    public void setIntegrationSafety(com.holos.integrationsconsole.IntegrationSafety integrationSafety) {
        this.integrationSafety = integrationSafety;
    }

    public CrmConnectionService(CrmConnectionRepository repository) {
        this.repository = repository;
    }

    /** Create-or-replace: a tenant has exactly one CRM connection at a time (the real column
     * constraint {@code crm_connection.tenant_id UNIQUE} enforces this even if a caller races this
     * check), so reconnecting to a different provider replaces the old row rather than accumulating
     * stale ones.
     *
     * <p>{@code flush()} between the delete and the insert is required, not defensive: without it,
     * Hibernate is free to defer the DELETE's SQL past the INSERT's inside the same transaction,
     * and the INSERT then trips {@code crm_connection.tenant_id}'s own unique constraint against a
     * row that (from the database's perspective, mid-transaction) still exists — caught live, by a
     * real reconnect-to-a-different-provider test, not by inspection. */
    @Transactional
    public CrmConnection connect(
            String tenantId, CrmProvider provider, String accessToken, String secondaryCredential,
            String apiDomain, String activityConfig, Authentication authentication, String rotatedByFallback
    ) {
        if (integrationSafety != null) {
            integrationSafety.validateSetup(provider == null ? null : provider.name(), accessToken, secondaryCredential, apiDomain);
            integrationSafety.beforeChange(tenantId, "crm");
        }
        if (activityConfig != null && !activityConfig.isBlank() && !activityConfig.matches("[0-9]{1,9}"))
            throw new IllegalArgumentException("activityConfig must be a numeric activity event code");
        CrmConnection replacement =
                new CrmConnection(tenantId, provider, accessToken, secondaryCredential, apiDomain, activityConfig);
        Instant now = Instant.now();
        repository.findByTenantId(tenantId).ifPresent(existing -> {
            // C4: a real rotation, not just a fresh connect -- preserve when this connection was
            // first made and stamp who/when just rotated it, before the old row is gone.
            replacement.preserveOriginalCreatedAt(existing.getCreatedAt());
            replacement.markRotated(now, AuthenticatedActor.resolve(authentication, rotatedByFallback));
            repository.delete(existing);
            repository.flush();
        });
        CrmConnection saved = repository.saveAndFlush(replacement);
        if (integrationSafety != null) integrationSafety.connected(tenantId, "crm", saved.getId(), provider.name(),
                AuthenticatedActor.resolve(authentication, rotatedByFallback));
        return saved;
    }

    public Optional<CrmConnection> find(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    @Transactional
    public void disconnect(String tenantId) {
        if (integrationSafety != null) integrationSafety.beforeChange(tenantId, "crm");
        CrmConnection connection = repository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No CRM connection for tenant: " + tenantId));
        repository.delete(connection);
        if (integrationSafety != null) integrationSafety.disconnected(tenantId, "crm", AuthenticatedActor.resolve(
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(), null));
    }
}
