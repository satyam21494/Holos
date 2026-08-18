package com.holos.security.rbac;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantUserRoleAssignmentService {

    private final TenantUserRoleAssignmentRepository repository;

    public TenantUserRoleAssignmentService(TenantUserRoleAssignmentRepository repository) {
        this.repository = repository;
    }

    /**
     * Resolves the role a successfully-authenticated subject holds for a tenant, bootstrapping the
     * very first assignment: the first person to ever complete SSO for a tenant becomes its
     * {@link TenantRole#TENANT_ADMIN} automatically (the same "first user becomes admin" pattern
     * most real multi-tenant SaaS platforms use to escape the chicken-and-egg problem of "someone
     * has to be able to grant the first role"). Every subsequent unrecognized subject is denied,
     * fail closed, until an existing {@code TENANT_ADMIN} explicitly grants them a role via
     * {@link #assign} — a login succeeding does not by itself imply any Holos entitlement.
     */
    @Transactional
    public Optional<TenantRole> resolveOrBootstrap(String tenantId, String subject) {
        Optional<TenantUserRoleAssignment> existing = repository.findByTenantIdAndSubject(tenantId, subject);
        if (existing.isPresent()) {
            return Optional.of(existing.get().getRole());
        }
        if (repository.existsByTenantId(tenantId)) {
            // Assignments already exist for this tenant, but not for this subject: this is not the
            // bootstrap case, it is an unrecognized user. Deny rather than default to any role.
            return Optional.empty();
        }
        try {
            repository.save(new TenantUserRoleAssignment(tenantId, subject, TenantRole.TENANT_ADMIN));
            return Optional.of(TenantRole.TENANT_ADMIN);
        } catch (DataIntegrityViolationException raced) {
            // Another request bootstrapped this tenant first (or this same subject) between the
            // existsByTenantId check and this save; the loser reads back whatever the winner wrote
            // rather than erroring, since the outcome ("this tenant now has an admin") is correct
            // either way.
            return repository.findByTenantIdAndSubject(tenantId, subject).map(TenantUserRoleAssignment::getRole);
        }
    }

    @Transactional
    public TenantUserRoleAssignment assign(String tenantId, String subject, TenantRole role) {
        return repository.findByTenantIdAndSubject(tenantId, subject)
                .map(existing -> {
                    existing.changeRole(role);
                    return existing;
                })
                .orElseGet(() -> repository.save(new TenantUserRoleAssignment(tenantId, subject, role)));
    }

    @Transactional(readOnly = true)
    public List<TenantUserRoleAssignment> list(String tenantId) {
        return repository.findByTenantIdOrderByCreatedAtAsc(tenantId);
    }

    @Transactional
    public void revoke(String tenantId, String subject) {
        TenantUserRoleAssignment assignment = repository.findByTenantIdAndSubject(tenantId, subject)
                .orElseThrow(() -> new EntityNotFoundException("No role assignment for " + subject + " on tenant: " + tenantId));
        repository.delete(assignment);
    }
}
