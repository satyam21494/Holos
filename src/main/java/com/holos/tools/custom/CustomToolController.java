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
    @org.springframework.beans.factory.annotation.Autowired private CustomToolCredentialService credentials;
    @org.springframework.beans.factory.annotation.Autowired private CustomToolDependencyService dependencies;
    @org.springframework.beans.factory.annotation.Autowired private CustomToolActivityService activity;
    @org.springframework.beans.factory.annotation.Autowired private CustomToolExecutionService execution;
    @org.springframework.beans.factory.annotation.Autowired private com.holos.sessions.CallSessionPersistence sessions;
    @org.springframework.beans.factory.annotation.Autowired private com.holos.tenant.TenantRepository tenants;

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
    public void disable(@PathVariable String tenantId, @PathVariable String toolName,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean confirm) {
        service.disable(tenantId, toolName, confirm);
    }

    @org.springframework.web.bind.annotation.PutMapping("/{toolName}")
    public CustomToolResponse update(@PathVariable String tenantId, @PathVariable String toolName,
            @Valid @RequestBody UpdateCustomToolRequest request) {
        return CustomToolResponse.from(service.update(tenantId, toolName, request));
    }

    @GetMapping("/{toolName}/dependencies")
    public List<CustomToolDependencyService.Dependency> dependencies(@PathVariable String tenantId, @PathVariable String toolName) {
        service.require(tenantId, toolName);
        return dependencies.find(tenantId, toolName);
    }

    public record TestRequest(java.util.Map<String, Object> params, boolean authorized, boolean confirmed,
            @jakarta.validation.constraints.Size(max = 100) String sessionId) {
        @Override public String toString() { return "TestRequest[redacted]"; }
    }

    @PostMapping("/{toolName}/test")
    public CustomToolExecution test(@PathVariable String tenantId, @PathVariable String toolName,
            @Valid @RequestBody TestRequest request) {
        var definition = service.require(tenantId, toolName);
        if (!request.authorized() || !request.confirmed()) {
            throw new IllegalArgumentException("Testing makes a real outbound request: authorized and confirmed must both be true.");
        }
        com.holos.domain.CallSession session;
        if (request.sessionId() != null && !request.sessionId().isBlank()) {
            session = sessions.findActive(request.sessionId()).filter(s -> tenantId.equals(s.getTenantId()))
                    .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Active tenant session not found."));
        } else {
            if (definition.getAuthLevel() != com.holos.tools.ToolAuthLevel.NONE) {
                throw new IllegalArgumentException("This tool requires an active customer session; provide sessionId.");
            }
            session = new com.holos.domain.CallSession("tooltest_" + java.util.UUID.randomUUID(), "test", tenantId);
        }
        var industry = tenants.findByTenantId(tenantId).map(com.holos.tenant.TenantRecord::getIndustry)
                .orElse(com.holos.industry.IndustryType.FINANCIAL_SERVICES);
        return execution.executeTracked(session, industry, toolName, request.params(), "TEST", true).activity();
    }

    @GetMapping("/activity")
    public CustomToolActivityService.Page activity(@PathVariable String tenantId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String toolName,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String status,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String q,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String query,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "25") int size) {
        return activity.search(tenantId, toolName, status, q == null ? query : q, page, size);
    }

    @GetMapping("/activity/{executionId}")
    public CustomToolExecution activity(@PathVariable String tenantId, @PathVariable String executionId) {
        return activity.require(tenantId, executionId);
    }

    @GetMapping("/credentials")
    public List<CustomToolCredentialService.Response> credentials(@PathVariable String tenantId) { return credentials.list(tenantId); }

    @PostMapping("/credentials") @ResponseStatus(HttpStatus.CREATED)
    public CustomToolCredentialService.Response createCredential(@PathVariable String tenantId,
            @Valid @RequestBody ToolCredentialRequest request) { return credentials.save(tenantId, null, request); }

    @org.springframework.web.bind.annotation.PutMapping("/credentials/{credentialId}")
    public CustomToolCredentialService.Response updateCredential(@PathVariable String tenantId, @PathVariable String credentialId,
            @Valid @RequestBody ToolCredentialRequest request) { return credentials.save(tenantId, credentialId, request); }

    @DeleteMapping("/credentials/{credentialId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disableCredential(@PathVariable String tenantId, @PathVariable String credentialId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean confirm) {
        credentials.disable(tenantId, credentialId, confirm);
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(CustomToolConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public org.springframework.http.ProblemDetail conflict(CustomToolConflictException exception) {
        var problem = org.springframework.http.ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setProperty("dependencies", exception.dependencies());
        return problem;
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.orm.ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public org.springframework.http.ProblemDetail stale() {
        return org.springframework.http.ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Tool changed concurrently; reload before saving.");
    }
}
