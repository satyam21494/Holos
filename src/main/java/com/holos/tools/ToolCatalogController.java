package com.holos.tools;

import com.holos.industry.IndustryType;
import com.holos.security.rbac.TenantAdminAuthorization;
import com.holos.tools.custom.CustomToolDefinitionService;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.Comparator;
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
 * Tenant-scoped catalogue used by the graph builder's Tools/functions/MCP panel. {@code list} stays
 * open to any tenant member the builder itself is open to (matching {@code AgentController}'s own
 * unguarded-at-class-level pattern) — but registering or disabling a custom tool points the platform
 * at an arbitrary tenant-supplied URL it will later call during real conversations, which is the
 * exact same risk {@code CustomToolController} (the older, {@code /custom-tools} sibling of this
 * endpoint backed by the identical {@link CustomToolDefinitionService#register}) already gates at
 * {@link TenantAdminAuthorization}. This controller must apply the same bar to the same operation.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/tools")
public class ToolCatalogController {

    private final ToolRegistry toolRegistry;
    private final CustomToolDefinitionService customToolDefinitionService;

    public ToolCatalogController(
            ToolRegistry toolRegistry,
            CustomToolDefinitionService customToolDefinitionService
    ) {
        this.toolRegistry = toolRegistry;
        this.customToolDefinitionService = customToolDefinitionService;
    }

    @GetMapping
    public List<ToolCatalogResponse> list(@PathVariable String tenantId) {
        List<ToolCatalogResponse> tools = new ArrayList<>();
        tools.addAll(toolRegistry.all().stream().map(ToolCatalogResponse::builtIn).toList());
        tools.addAll(customToolDefinitionService.listForTenant(tenantId).stream()
                .filter(com.holos.tools.custom.CustomToolDefinition::isEnabled)
                .map(ToolCatalogResponse::custom)
                .toList());
        return tools.stream()
                .sorted(Comparator.comparing(ToolCatalogResponse::source).thenComparing(ToolCatalogResponse::toolName))
                .toList();
    }

    @PostMapping("/custom")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public ToolCatalogResponse createCustomTool(
            @PathVariable String tenantId,
            @Valid @RequestBody CustomToolCreateRequest request
    ) {
        Set<IndustryType> industries = request.industries() == null
                ? Set.of()
                : request.industries().stream().map(IndustryType::from).collect(java.util.stream.Collectors.toUnmodifiableSet());
        return ToolCatalogResponse.custom(customToolDefinitionService.register(
                tenantId,
                request.toolName(),
                request.description(),
                industries,
                request.endpointUrl(),
                request.requestSchemaJson(),
                request.authLevel(),
                request.piiClass(),
                request.idempotency(),
                request.confirmationRequired(),
                request.timeoutMs(),
                request.maxAttempts()
        ));
    }

    @DeleteMapping("/custom/{toolName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public void disableCustomTool(@PathVariable String tenantId, @PathVariable String toolName) {
        customToolDefinitionService.disable(tenantId, toolName);
    }
}
