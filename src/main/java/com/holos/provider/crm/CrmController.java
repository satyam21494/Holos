package com.holos.provider.crm;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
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
import org.springframework.web.server.ResponseStatusException;

/**
 * CRM connection management and an explicit sync trigger — Zoho/LeadSquared (India),
 * HubSpot/Salesforce (Global), selected per tenant via {@link CrmConnection}, dispatched by
 * {@link TenantRoutedCrmSyncPort}. Tenant-scoped the same way every other new controller this
 * stage added already is; entitlement enforced centrally by {@code TenantContextInterceptor}.
 * {@code TENANT_ADMIN}-or-higher only -- see {@link TenantAdminAuthorization} -- including
 * {@code /sync}: triggering an integration sync is an operational action, not agent authoring.
 *
 * <p>{@code /sync} is a deliberately explicit, caller-triggered action, not an automatic
 * outbox-driven relay the way {@code WebhookDeliveryRelay} is: most domain events in this codebase
 * carry no reliable customer phone number in their payload to sync a CRM contact against, and
 * {@code CallSession} — which does have one — has no live orchestration hook calling this yet,
 * the same not-yet-wired gap already named for {@code SmsProviderPort}'s {@code send_sms}. Wiring
 * an automatic "sync when a call ends" trigger is real, separate, deferred work.
 */
@RestController
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
@RequestMapping("/api/v1/tenants/{tenantId}/crm")
public class CrmController {

    private final CrmConnectionService connectionService;
    private final CrmSyncPort crmSyncPort;

    public CrmController(CrmConnectionService connectionService, CrmSyncPort crmSyncPort) {
        this.connectionService = connectionService;
        this.crmSyncPort = crmSyncPort;
    }

    @PutMapping("/connection")
    public CrmConnectionResponse connect(
            @PathVariable String tenantId, @RequestBody ConnectCrmRequest request, Authentication authentication
    ) {
        CrmConnection connection = connectionService.connect(
                tenantId, request.provider(), request.accessToken(), request.secondaryCredential(),
                request.apiDomain(), request.activityConfig(), authentication, request.rotatedBy());
        return CrmConnectionResponse.from(connection);
    }

    @GetMapping("/connection")
    public CrmConnectionResponse connection(@PathVariable String tenantId) {
        return connectionService.find(tenantId)
                .map(CrmConnectionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No CRM connection for tenant: " + tenantId));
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

    @PostMapping("/sync")
    public void sync(@PathVariable String tenantId, @RequestBody CrmSyncRequest request) {
        try {
            crmSyncPort.syncInteraction(new CrmInteraction(
                    tenantId, request.customerPhoneNumber(), request.customerName(), request.summary(), Instant.now()));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
