package com.holos.telephony;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The Stage 6 "1600/140 series number provisioning support" checklist item. {@code POST} (buying a
 * real number from a live provider -- a real, cost-incurring action) stays gated behind {@code
 * agent.telephony-provisioning.enabled} (off by default, matching every other new integration in
 * this codebase), so it is never one misconfigured environment variable away from happening by
 * accident.
 *
 * <p>{@code GET}/{@code PUT} used to be gated by the same class-level {@code
 * @ConditionalOnProperty}, which was wrong for both: neither costs anything -- listing is a read,
 * and binding an agent to a number is a purely internal state change, no different from binding an
 * agent inside the graph editor. With the whole controller absent, a tenant whose numbers exist
 * some other way (ported in, provisioned before the flag was toggled, or -- confirmed live against
 * this codebase's own demo-seed tenant -- inserted directly by a seeding/migration path) saw {@code
 * GET} 404 and console.html's "No numbers in this workspace yet" for numbers that were very much
 * there, with no way to tell "empty" apart from "this read is turned off." Now only {@link
 * #provision} checks the flag, via {@link #provisioningEnabled} rather than
 * {@code @ConditionalOnProperty}, since a class-level conditional can't gate one method and leave
 * its siblings registered. {@code TENANT_ADMIN}-or-higher only -- see {@link
 * TenantAdminAuthorization}.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/phone-numbers")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class NumberProvisioningController {

    private final NumberProvisioningService service;
    private final boolean provisioningEnabled;

    public NumberProvisioningController(
            NumberProvisioningService service,
            @Value("${agent.telephony-provisioning.enabled:false}") boolean provisioningEnabled
    ) {
        this.service = service;
        this.provisioningEnabled = provisioningEnabled;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantPhoneNumberResponse provision(
            @PathVariable String tenantId, @Valid @RequestBody ProvisionNumberRequest request
    ) {
        if (!provisioningEnabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Automatic number provisioning is not enabled for this deployment.");
        }
        try {
            TenantPhoneNumber number = service.provision(tenantId, request.series(), request.friendlyName());
            return TenantPhoneNumberResponse.from(number);
        } catch (NoAvailableNumberException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        } catch (ExotelApiException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, exception.getMessage());
        }
    }

    @GetMapping
    public List<TenantPhoneNumberResponse> list(@PathVariable String tenantId) {
        return service.listForTenant(tenantId).stream()
                .map(number -> TenantPhoneNumberResponse.from(number, service.resolveAgentId(number)))
                .toList();
    }

    /** Closes the "which agent handles calls to this number" gap: without this, a live inbound call
     * has no way to resolve which tenant's, let alone which agent's, prompt to use. */
    @PutMapping("/{numberId}/agent")
    public TenantPhoneNumberResponse bindAgent(
            @PathVariable String tenantId, @PathVariable Long numberId, @Valid @RequestBody BindAgentRequest request
    ) {
        try {
            TenantPhoneNumber number = service.bindAgent(tenantId, numberId, request.agentId());
            return TenantPhoneNumberResponse.from(number, request.agentId());
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
