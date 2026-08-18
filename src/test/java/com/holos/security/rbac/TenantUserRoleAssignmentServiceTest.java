package com.holos.security.rbac;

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
class TenantUserRoleAssignmentServiceTest {

    @Autowired
    private TenantUserRoleAssignmentService service;

    @Test
    void theFirstSubjectForATenantIsBootstrappedAsTenantAdmin() {
        var role = service.resolveOrBootstrap("rbac-svc-bootstrap", "first@example.com");

        assertThat(role).contains(TenantRole.TENANT_ADMIN);
    }

    @Test
    void aSecondUnknownSubjectForAnAlreadyBootstrappedTenantIsDenied() {
        service.resolveOrBootstrap("rbac-svc-second-unknown", "first@example.com");

        var role = service.resolveOrBootstrap("rbac-svc-second-unknown", "stranger@example.com");

        assertThat(role).isEmpty();
    }

    @Test
    void assigningAKnownSubjectAnotherRoleUpdatesRatherThanDuplicates() {
        service.assign("rbac-svc-update", "user@example.com", TenantRole.AGENT_DESIGNER);
        service.assign("rbac-svc-update", "user@example.com", TenantRole.TENANT_ADMIN);

        List<TenantUserRoleAssignment> assignments = service.list("rbac-svc-update");

        assertThat(assignments).hasSize(1);
        assertThat(assignments.get(0).getRole()).isEqualTo(TenantRole.TENANT_ADMIN);
    }

    @Test
    void resolveAfterAnExplicitAssignReturnsThatRoleNotBootstrap() {
        service.resolveOrBootstrap("rbac-svc-explicit", "admin@example.com");
        service.assign("rbac-svc-explicit", "designer@example.com", TenantRole.AGENT_DESIGNER);

        var role = service.resolveOrBootstrap("rbac-svc-explicit", "designer@example.com");

        assertThat(role).contains(TenantRole.AGENT_DESIGNER);
    }

    @Test
    void revokingRemovesTheAssignmentEntirely() {
        service.assign("rbac-svc-revoke", "user@example.com", TenantRole.AGENT_DESIGNER);

        service.revoke("rbac-svc-revoke", "user@example.com");

        assertThat(service.list("rbac-svc-revoke")).isEmpty();
    }

    @Test
    void revokingAnUnknownAssignmentThrows() {
        assertThatThrownBy(() -> service.revoke("rbac-svc-revoke-unknown", "nobody@example.com"))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
