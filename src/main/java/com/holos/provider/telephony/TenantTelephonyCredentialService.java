package com.holos.provider.telephony;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantTelephonyCredentialService {

    private final TenantTelephonyCredentialRepository repository;

    public TenantTelephonyCredentialService(TenantTelephonyCredentialRepository repository) {
        this.repository = repository;
    }

    /** Create-or-replace, scoped to (tenant, provider) -- the real unique constraint enforces
     * this even if a caller races the check. Same {@code flush()}-between-delete-and-insert
     * discipline {@code CrmConnectionService.connect} already established: without it Hibernate
     * can defer the DELETE past the INSERT within the same transaction and trip the unique
     * constraint against a row that, mid-transaction, still exists. */
    @Transactional
    public TenantTelephonyCredential connect(
            String tenantId,
            TelephonyCredentialProvider provider,
            String accountSid,
            String authToken,
            String apiKey,
            String fromNumber,
            String subdomain,
            String smsSenderId,
            String smsDltEntityId,
            String smsDltTemplateId
    ) {
        repository.findByTenantIdAndProvider(tenantId, provider).ifPresent(existing -> {
            repository.delete(existing);
            repository.flush();
        });
        // Same default Exotel's own dashboard and this codebase's platform-level config both use
        // (see application.yml's EXOTEL_SUBDOMAIN default) -- an unset subdomain must not resolve
        // to a literal "https://null" base URL at send time.
        String resolvedSubdomain = provider == TelephonyCredentialProvider.EXOTEL && (subdomain == null || subdomain.isBlank())
                ? "api.in.exotel.com"
                : subdomain;
        return repository.save(new TenantTelephonyCredential(
                tenantId, provider, accountSid, authToken, apiKey, fromNumber, resolvedSubdomain,
                smsSenderId, smsDltEntityId, smsDltTemplateId
        ));
    }

    public Optional<TenantTelephonyCredential> find(String tenantId, TelephonyCredentialProvider provider) {
        return repository.findByTenantIdAndProvider(tenantId, provider);
    }

    public List<TenantTelephonyCredential> list(String tenantId) {
        return repository.findByTenantIdOrderByCreatedAtAsc(tenantId);
    }

    @Transactional
    public void disconnect(String tenantId, TelephonyCredentialProvider provider) {
        TenantTelephonyCredential credential = repository.findByTenantIdAndProvider(tenantId, provider)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No " + provider + " credential for tenant: " + tenantId));
        repository.delete(credential);
    }
}
