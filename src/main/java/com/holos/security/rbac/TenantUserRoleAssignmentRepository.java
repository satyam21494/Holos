package com.holos.security.rbac;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantUserRoleAssignmentRepository extends JpaRepository<TenantUserRoleAssignment, Long> {

    Optional<TenantUserRoleAssignment> findByTenantIdAndSubject(String tenantId, String subject);

    List<TenantUserRoleAssignment> findByTenantIdOrderByCreatedAtAsc(String tenantId);

    boolean existsByTenantId(String tenantId);
}
