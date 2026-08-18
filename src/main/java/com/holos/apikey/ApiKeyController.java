package com.holos.apikey;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Self-serve API key management — tenant-scoped the same way every other Stage 8 controller
 * already is, entitlement enforced centrally by {@code TenantContextInterceptor}.
 * {@code TENANT_ADMIN}-or-higher only -- see {@link TenantAdminAuthorization}. This does not affect
 * {@code SignupService}'s own first-key issuance, which calls {@code ApiKeyService} directly, never
 * through this controller.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/api-keys")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssuedApiKey issue(@PathVariable String tenantId, @Valid @RequestBody IssueApiKeyRequest request) {
        return apiKeyService.issue(tenantId, request.label());
    }

    @GetMapping
    public List<ApiKeyResponse> list(@PathVariable String tenantId) {
        return apiKeyService.list(tenantId);
    }

    @DeleteMapping("/{keyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String tenantId, @PathVariable Long keyId) {
        try {
            apiKeyService.revoke(tenantId, keyId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
