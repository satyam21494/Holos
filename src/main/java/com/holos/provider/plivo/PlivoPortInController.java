package com.holos.provider.plivo;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/tenants/{tenantId}/plivo/port-in")
@ConditionalOnProperty(name = "agent.voice.plivo.number-management-enabled", havingValue = "true")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class PlivoPortInController {
    private final PlivoPortInService service;
    public PlivoPortInController(PlivoPortInService service) { this.service = service; }
    @GetMapping public List<PlivoPortInOrder> list(@PathVariable String tenantId) { return service.list(tenantId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public PlivoPortInOrder create(@PathVariable String tenantId, @Valid @RequestBody CreatePlivoPortInRequest request) { return service.create(tenantId, request); }
    @PostMapping("/{id}/submit") public PlivoPortInOrder submit(@PathVariable String tenantId, @PathVariable Long id) { return service.submit(tenantId, id); }
    @PutMapping("/{id}/status") public PlivoPortInOrder status(@PathVariable String tenantId, @PathVariable Long id, @Valid @RequestBody StatusRequest request) { return service.updateStatus(tenantId, id, request.status()); }
    @DeleteMapping("/{id}") public PlivoPortInOrder cancel(@PathVariable String tenantId, @PathVariable Long id) { return service.cancel(tenantId, id); }
    public record StatusRequest(@NotNull PlivoPortInStatus status) { }
}
