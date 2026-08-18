package com.holos.security.rbac;

import java.time.Instant;

public record TenantUserRoleResponse(String subject, TenantRole role, Instant createdAt) {

    public static TenantUserRoleResponse from(TenantUserRoleAssignment assignment) {
        return new TenantUserRoleResponse(assignment.getSubject(), assignment.getRole(), assignment.getCreatedAt());
    }
}
