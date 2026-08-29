package com.holos.provider.telephony;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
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
import org.springframework.web.server.ResponseStatusException;

/**
 * Lets a tenant bring their own Twilio/Exotel account instead of riding on the platform's shared
 * one -- see {@link TenantTelephonyCredential}'s own javadoc. {@code TENANT_ADMIN}-or-higher only,
 * the same gate every other tenant-configuration controller in this codebase uses (CRM, webhooks,
 * telephony provisioning): these are real third-party account credentials, not agent-authoring.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/telephony-credentials")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class TenantTelephonyCredentialController {

    private final TenantTelephonyCredentialService service;

    public TenantTelephonyCredentialController(TenantTelephonyCredentialService service) {
        this.service = service;
    }

    @PutMapping("/{provider}")
    public TenantTelephonyCredentialResponse connect(
            @PathVariable String tenantId,
            @PathVariable TelephonyCredentialProvider provider,
            @Valid @RequestBody ConnectTelephonyCredentialRequest request,
            Authentication authentication
    ) {
        TenantTelephonyCredential credential = service.connect(
                tenantId,
                provider,
                request.accountSid(),
                request.authToken(),
                request.apiKey(),
                request.fromNumber(),
                request.subdomain(),
                request.smsSenderId(),
                request.smsDltEntityId(),
                request.smsDltTemplateId(),
                authentication,
                request.rotatedBy()
        );
        return TenantTelephonyCredentialResponse.from(credential);
    }

    /** The "zero setup burden" alternative to {@link #connect}: creates a real Twilio Subaccount
     * under the platform's own master account and connects it for the tenant automatically. Every
     * SMS sent against the resulting credential is metered back to the tenant unconditionally --
     * see {@code TwilioSmsClient.send} and {@link TelephonyCredentialSource}'s own javadoc. */
    @PostMapping("/TWILIO/subaccount")
    public TenantTelephonyCredentialResponse provisionTwilioSubaccount(
            @PathVariable String tenantId, @RequestBody(required = false) ProvisionTwilioSubaccountRequest request
    ) {
        String friendlyName = request == null ? null : request.friendlyName();
        TenantTelephonyCredential credential = service.provisionTwilioSubaccount(tenantId, friendlyName);
        return TenantTelephonyCredentialResponse.from(credential);
    }

    /** The Plivo equivalent of {@link #provisionTwilioSubaccount}: creates a real Plivo Subaccount
     * under the platform's own master account and connects it for the tenant automatically. Credential
     * storage only — see {@code TelephonyCredentialProvider}'s own javadoc for why live Plivo call
     * handling is deliberately not built yet. */
    @PostMapping("/PLIVO/subaccount")
    public TenantTelephonyCredentialResponse provisionPlivoSubaccount(
            @PathVariable String tenantId, @RequestBody(required = false) ProvisionPlivoSubaccountRequest request
    ) {
        String name = request == null ? null : request.name();
        TenantTelephonyCredential credential = service.provisionPlivoSubaccount(tenantId, name);
        return TenantTelephonyCredentialResponse.from(credential);
    }

    @GetMapping
    public List<TenantTelephonyCredentialResponse> list(@PathVariable String tenantId) {
        return service.list(tenantId).stream().map(TenantTelephonyCredentialResponse::from).toList();
    }

    @GetMapping("/{provider}")
    public TenantTelephonyCredentialResponse get(
            @PathVariable String tenantId, @PathVariable TelephonyCredentialProvider provider
    ) {
        return service.find(tenantId, provider)
                .map(TenantTelephonyCredentialResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No " + provider + " credential for tenant: " + tenantId));
    }

    @DeleteMapping("/{provider}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable String tenantId, @PathVariable TelephonyCredentialProvider provider) {
        try {
            service.disconnect(tenantId, provider);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
