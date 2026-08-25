package com.holos.provider.plivo;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/plivo/sip")
@ConditionalOnProperty(name = "agent.voice.plivo.sip-management-enabled", havingValue = "true")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class PlivoSipReferController {
    private final PlivoSipReferService service;
    public PlivoSipReferController(PlivoSipReferService service) { this.service = service; }
    @PostMapping("/refer")
    public PlivoSipReferResult refer(@org.springframework.web.bind.annotation.PathVariable String tenantId,
                                     @Valid @RequestBody PlivoSipReferRequest request) { return service.transfer(tenantId, request); }
}
