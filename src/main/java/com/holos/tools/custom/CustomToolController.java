package com.holos.tools.custom;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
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

/**
 * The REST surface for tenant-declared webhook tools — the gap the 2026-08-20 frontend audit found
 * (docs/frontend-gap-analysis.md §6.3): {@code custom_tool_definition}, its service, its invoker and
 * its executor all existed and worked, but nothing in the codebase referenced them from a
 * controller, so a tenant could not declare a tool over HTTP at all, let alone from a UI.
 *
 * <p>{@code TENANT_ADMIN}-or-higher only, the same bar {@code NumberProvisioningController} and
 * {@code TenantTelephonyCredentialController} apply: registering a tool points the platform at an
 * arbitrary tenant-supplied URL that it will then call during real conversations, which is
 * materially closer to administering the tenant than to authoring an agent.
 *
 * <p>Registration is where every guard already lives — {@code CustomToolDefinitionService} rejects a
 * name that collides with a built-in tool, an endpoint that is not genuinely public (its own SSRF
 * check), malformed JSON schema, and a state-changing tool that does not require authentication.
 * This controller adds none of its own and re-implements none of them.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/custom-tools")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class CustomToolController {

    private final CustomToolDefinitionService service;

    public CustomToolController(CustomToolDefinitionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomToolResponse register(
            @PathVariable String tenantId, @Valid @RequestBody RegisterCustomToolRequest request
    ) {
        CustomToolDefinition definition = service.register(
                tenantId,
                request.toolName(),
                request.description(),
                request.industries() == null ? Set.of() : request.industries(),
                request.endpointUrl(),
                request.requestSchemaJson(),
                request.authLevel(),
                request.piiClass(),
                request.idempotency(),
                request.confirmationRequired(),
                request.timeoutMs(),
                request.maxAttempts()
        );
        return CustomToolResponse.from(definition);
    }

    @GetMapping
    public List<CustomToolResponse> list(@PathVariable String tenantId) {
        return service.listForTenant(tenantId).stream().map(CustomToolResponse::from).toList();
    }

    /**
     * Disable, not delete: a tool that has already run appears in call transcripts and audit
     * records, and removing the row would leave those pointing at nothing.
     * {@code CustomToolDefinitionService.findEnabled} already filters disabled tools out of every
     * execution path, so this is a real off switch rather than a soft one.
     */
    @DeleteMapping("/{toolName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disable(@PathVariable String tenantId, @PathVariable String toolName) {
        service.disable(tenantId, toolName);
    }
}
