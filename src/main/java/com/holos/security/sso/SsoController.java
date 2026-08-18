package com.holos.security.sso;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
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
 * SSO connection management. Tenant-scoped the same way every other Stage 8/9 controller already
 * is; entitlement enforced centrally by {@code TenantContextInterceptor}. The registration id a
 * tenant's IdP will be reached at is this same {@code tenantId} -- see {@link SsoConnection}'s
 * javadoc. {@code TENANT_ADMIN}-or-higher only -- see {@link TenantAdminAuthorization}.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/sso")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class SsoController {

    private final SsoConnectionService connectionService;

    public SsoController(SsoConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @PutMapping("/connection")
    public SsoConnectionResponse connect(@PathVariable String tenantId, @Valid @RequestBody ConnectSsoRequest request) {
        try {
            return SsoConnectionResponse.from(connectionService.connect(tenantId, request));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    @GetMapping("/connection")
    public SsoConnectionResponse connection(@PathVariable String tenantId) {
        return connectionService.find(tenantId)
                .map(SsoConnectionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No SSO connection for tenant: " + tenantId));
    }

    @DeleteMapping("/connection")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable String tenantId) {
        try {
            connectionService.disconnect(tenantId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
