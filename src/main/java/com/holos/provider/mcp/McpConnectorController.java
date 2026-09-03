package com.holos.provider.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.holos.security.AuthenticatedActor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/mcp/connectors")
@PreAuthorize("@securityGate.disabled() or hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','ADMIN','OPERATOR')")
public class McpConnectorController {
    private final McpConnectorService service;
    public McpConnectorController(McpConnectorService service) { this.service = service; }

    @GetMapping public List<McpApi.Connector> list(@PathVariable String tenantId) { return service.list(tenantId); }
    @GetMapping("/{id}") public McpApi.Connector get(@PathVariable String tenantId, @PathVariable String id) { return service.get(tenantId, id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public McpApi.Connector create(@PathVariable String tenantId, @Valid @RequestBody McpApi.SaveConnector request, Authentication auth) {
        return service.create(tenantId, request, actor(auth));
    }
    @PutMapping("/{id}")
    public McpApi.Connector update(@PathVariable String tenantId, @PathVariable String id, @Valid @RequestBody McpApi.SaveConnector request, Authentication auth) {
        return service.update(tenantId, id, request, actor(auth));
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String tenantId, @PathVariable String id, Authentication auth) { service.delete(tenantId, id, actor(auth)); }
    @GetMapping("/{id}/tools") public JsonNode tools(@PathVariable String tenantId, @PathVariable String id) { return service.tools(tenantId, id); }
    @PostMapping("/{id}/test")
    public McpApi.Discovery test(@PathVariable String tenantId, @PathVariable String id, Authentication auth) { return service.test(tenantId, id, actor(auth)); }
    @PostMapping("/{id}/approvals")
    public McpApi.Approval approve(@PathVariable String tenantId, @PathVariable String id, @Valid @RequestBody McpApi.ApprovalRequest request, Authentication auth) {
        return service.approve(tenantId, id, request, actor(auth));
    }
    @PostMapping("/{id}/call")
    public McpApi.CallResult call(@PathVariable String tenantId, @PathVariable String id, @Valid @RequestBody McpApi.CallRequest request, Authentication auth) {
        return service.call(tenantId, id, request, actor(auth));
    }
    @GetMapping("/{id}/activity")
    public List<McpApi.Activity> activity(@PathVariable String tenantId, @PathVariable String id) { return service.activity(tenantId, id); }
    @GetMapping("/{id}/dependencies")
    public McpApi.Dependencies dependencies(@PathVariable String tenantId, @PathVariable String id) { return service.dependencies(tenantId, id); }
    private String actor(Authentication authentication) {
        String actor = AuthenticatedActor.resolve(authentication, "security-disabled");
        if (actor.length() > 200) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Actor identifier exceeds supported length");
        return actor;
    }
}
