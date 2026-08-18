package com.holos.security.rbac;

import jakarta.validation.constraints.NotNull;

public record AssignTenantRoleRequest(@NotNull TenantRole role) {
}
