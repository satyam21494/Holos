package com.holos.security.sso;

import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SsoConnectionService {

    private final SsoConnectionRepository repository;

    public SsoConnectionService(SsoConnectionRepository repository) {
        this.repository = repository;
    }

    /**
     * Create-or-replace: a tenant has exactly one SSO connection at a time. {@code flush()} between
     * the delete and the insert is required, not defensive -- the same real, live-caught reason
     * {@code CrmConnectionService.connect} already documents: Hibernate is free to defer the
     * DELETE's SQL past the INSERT's within one transaction, and the INSERT then trips
     * {@code sso_connection.tenant_id}'s own unique constraint against a row that, from the
     * database's mid-transaction perspective, still exists.
     */
    @Transactional
    public SsoConnection connect(String tenantId, ConnectSsoRequest request) {
        SsoConnection connection = switch (request.protocol()) {
            case OIDC -> {
                requireNonBlank(request.oidcIssuerUri(), "oidcIssuerUri");
                requireNonBlank(request.oidcClientId(), "oidcClientId");
                requireNonBlank(request.oidcClientSecret(), "oidcClientSecret");
                yield SsoConnection.oidc(tenantId, request.oidcIssuerUri(), request.oidcClientId(), request.oidcClientSecret());
            }
            case SAML -> {
                requireNonBlank(request.samlAssertingPartyEntityId(), "samlAssertingPartyEntityId");
                requireNonBlank(request.samlAssertingPartySsoUrl(), "samlAssertingPartySsoUrl");
                requireNonBlank(request.samlAssertingPartyCertificatePem(), "samlAssertingPartyCertificatePem");
                yield SsoConnection.saml(tenantId, request.samlAssertingPartyEntityId(), request.samlAssertingPartySsoUrl(), request.samlAssertingPartyCertificatePem());
            }
        };

        repository.findByTenantId(tenantId).ifPresent(existing -> {
            repository.delete(existing);
            repository.flush();
        });
        return repository.save(connection);
    }

    @Transactional(readOnly = true)
    public Optional<SsoConnection> find(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    @Transactional
    public void disconnect(String tenantId) {
        SsoConnection connection = repository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No SSO connection for tenant: " + tenantId));
        repository.delete(connection);
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required for this protocol");
        }
    }
}
