package com.holos.provider.telephony;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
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
 * Guides a tenant through India's real DLT registration process -- see
 * {@link TenantDltRegistrationService}'s own javadoc for why this is a status-tracked wizard and
 * not a single-call integration: no DLT platform exposes a public API a third party can submit
 * registrations through, so every step here is Holos recording what the tenant reports back from
 * their own DLT platform's own dashboard. {@code TENANT_ADMIN}-or-higher only, the same gate every
 * other tenant-configuration controller in this codebase uses.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/dlt-registration")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class TenantDltRegistrationController {

    private final TenantDltRegistrationService service;

    public TenantDltRegistrationController(TenantDltRegistrationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantDltRegistrationResponse start(
            @PathVariable String tenantId, @Valid @RequestBody StartDltRegistrationRequest request
    ) {
        try {
            TenantDltRegistration registration = service.start(
                    tenantId, request.dltPlatform(), request.companyName(), request.gstNumber(),
                    request.panNumber(), request.authorizedSignatoryName());
            return TenantDltRegistrationResponse.from(registration);
        } catch (DltRegistrationStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    @GetMapping
    public TenantDltRegistrationResponse get(@PathVariable String tenantId) {
        return TenantDltRegistrationResponse.from(find(tenantId));
    }

    @PostMapping("/entity/confirm")
    public TenantDltRegistrationResponse confirmEntityApproved(
            @PathVariable String tenantId, @Valid @RequestBody ConfirmEntityApprovedRequest request
    ) {
        return withStateErrorHandling(() ->
                service.confirmEntityApproved(tenantId, request.principalEntityId()));
    }

    @PostMapping("/sender-id")
    public TenantDltRegistrationResponse submitSenderId(
            @PathVariable String tenantId, @Valid @RequestBody SubmitSenderIdRequest request
    ) {
        return withStateErrorHandling(() ->
                service.submitSenderId(tenantId, request.desiredSenderId()));
    }

    @PostMapping("/sender-id/confirm")
    public TenantDltRegistrationResponse confirmSenderIdApproved(
            @PathVariable String tenantId, @Valid @RequestBody ConfirmSenderIdApprovedRequest request
    ) {
        return withStateErrorHandling(() ->
                service.confirmSenderIdApproved(tenantId, request.approvedSenderId()));
    }

    @PostMapping("/template")
    public TenantDltRegistrationResponse submitTemplate(
            @PathVariable String tenantId, @Valid @RequestBody SubmitTemplateRequest request
    ) {
        return withStateErrorHandling(() ->
                service.submitTemplate(tenantId, request.templateText()));
    }

    @PostMapping("/template/confirm")
    public TenantDltRegistrationResponse confirmTemplateApproved(
            @PathVariable String tenantId, @Valid @RequestBody ConfirmTemplateApprovedRequest request
    ) {
        return withStateErrorHandling(() ->
                service.confirmTemplateApproved(tenantId, request.dltTemplateId()));
    }

    @PostMapping("/activate")
    public TenantDltRegistrationResponse activate(
            @PathVariable String tenantId, @RequestBody(required = false) ActivateDltRegistrationRequest request
    ) {
        ActivateDltRegistrationRequest body = request == null
                ? new ActivateDltRegistrationRequest(null, null, null, null, null) : request;
        return withStateErrorHandling(() -> service.activate(
                tenantId, body.provider(), body.exotelAccountSid(), body.exotelApiKey(), body.exotelApiToken(), body.exotelSubdomain()));
    }

    private TenantDltRegistrationResponse withStateErrorHandling(java.util.function.Supplier<TenantDltRegistration> action) {
        try {
            return TenantDltRegistrationResponse.from(action.get());
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (DltRegistrationStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    private TenantDltRegistration find(String tenantId) {
        try {
            return service.find(tenantId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
