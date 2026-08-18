package com.holos.telephony;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The Stage 6 "1600/140 series number provisioning support" checklist item. Deliberately gated
 * behind {@code agent.telephony-provisioning.enabled} (off by default, matching every other new
 * integration in this codebase) rather than reachable out of the box: unlike most read paths this
 * rebuild has added, {@code POST .../phone-numbers} is a real, cost-incurring action against a live
 * provider — it rents an actual phone number — and should not be one misconfigured environment
 * variable away from happening by accident. {@code TENANT_ADMIN}-or-higher only -- see
 * {@link TenantAdminAuthorization}.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/phone-numbers")
@ConditionalOnProperty(name = "agent.telephony-provisioning.enabled", havingValue = "true")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class NumberProvisioningController {

    private final NumberProvisioningService service;

    public NumberProvisioningController(NumberProvisioningService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantPhoneNumberResponse provision(
            @PathVariable String tenantId, @Valid @RequestBody ProvisionNumberRequest request
    ) {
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
        return service.listForTenant(tenantId).stream().map(TenantPhoneNumberResponse::from).toList();
    }
}
