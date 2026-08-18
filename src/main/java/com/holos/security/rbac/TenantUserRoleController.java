package com.holos.security.rbac;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped role management — the missing piece named in
 * {@code docs/production-readiness-delta.md}: "no tenant-scoped role assignment store exists yet."
 * {@code TENANT_ADMIN}-or-higher only: an {@code AGENT_DESIGNER} must not be able to grant itself
 * or anyone else a role.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/roles")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class TenantUserRoleController {

    private final TenantUserRoleAssignmentService service;

    public TenantUserRoleController(TenantUserRoleAssignmentService service) {
        this.service = service;
    }

    @PutMapping("/{subject}")
    public TenantUserRoleResponse assign(
            @PathVariable String tenantId, @PathVariable String subject, @Valid @RequestBody AssignTenantRoleRequest request
    ) {
        return TenantUserRoleResponse.from(service.assign(tenantId, subject, request.role()));
    }

    @GetMapping
    public List<TenantUserRoleResponse> list(@PathVariable String tenantId) {
        return service.list(tenantId).stream().map(TenantUserRoleResponse::from).toList();
    }

    @DeleteMapping("/{subject}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String tenantId, @PathVariable String subject) {
        try {
            service.revoke(tenantId, subject);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
