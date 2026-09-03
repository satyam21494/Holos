package com.holos.provider.telephony;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guides a tenant through India's real DLT registration process instead of pretending Holos can
 * complete it for them -- no DLT platform (Jio TrueConnect, Airtel SmartPing, etc.) exposes a
 * public API a third party can submit registrations through, so every step here is: Holos records
 * what the tenant told it, tells them exactly what to go do on their own DLT platform's own
 * dashboard next, and only advances once they report back a real id/approval that platform issued
 * them. Nothing here fabricates an approval or an id.
 *
 * <p>The four real steps, matching {@code docs/holos-rebuild-plan.md} #13's own numbered
 * walkthrough:
 * <ol>
 *   <li>{@link #start} -- records the tenant's KYC (company/GST/PAN/signatory) and tells them to
 *   register as a Principal Entity on their chosen platform using it.</li>
 *   <li>{@link #confirmEntityApproved} then {@link #submitSenderId}/{@link #confirmSenderIdApproved}
 *   -- once the entity is approved, register a sender id under it.</li>
 *   <li>{@link #submitTemplate}/{@link #confirmTemplateApproved} -- register the exact SMS
 *   template text.</li>
 *   <li>{@link #activate} -- once all three are approved, wires the tenant's own sender
 *   id/entity/template ids into a real {@link TenantTelephonyCredential} via
 *   {@link TenantTelephonyCredentialService#connect}, either against the tenant's own account
 *   for the chosen provider (if they supply one -- then it is
 *   {@link TelephonyCredentialSource#TENANT_PROVIDED}, their own vendor bill) or against the
 *   platform's shared account for that provider (if they don't -- then it is
 *   {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT}, Holos's own bill, metered back
 *   to the tenant exactly like a real Twilio Subaccount is). Defaults to Holos's own in-house
 *   gateway ({@link TelephonyCredentialProvider#HOLOS_GATEWAY}) since the decision to move off
 *   Exotel as the default India SMS vendor; {@link TelephonyCredentialProvider#EXOTEL} stays
 *   available for a tenant explicitly choosing it. Either way the SMS goes out under the tenant's
 *   own registered brand, not Holos's shared default sender id -- that is the entire point of
 *   doing this.</li>
 * </ol>
 */
@Service
public class TenantDltRegistrationService {

    private final TenantDltRegistrationRepository repository;
    private final TenantTelephonyCredentialService credentialService;

    public TenantDltRegistrationService(
            TenantDltRegistrationRepository repository, TenantTelephonyCredentialService credentialService
    ) {
        this.repository = repository;
        this.credentialService = credentialService;
    }

    @Transactional
    public TenantDltRegistration start(
            String tenantId,
            DltPlatform dltPlatform,
            String companyName,
            String gstNumber,
            String panNumber,
            String authorizedSignatoryName
    ) {
        repository.findByTenantId(tenantId).ifPresent(existing -> {
            throw new DltRegistrationStateException(
                    "Tenant " + tenantId + " already has a DLT registration in progress (status "
                            + existing.getStatus() + ") -- there is no restart, only forward progress");
        });
        return repository.save(new TenantDltRegistration(
                tenantId, dltPlatform, companyName, gstNumber, panNumber, authorizedSignatoryName));
    }

    @Transactional
    public TenantDltRegistration confirmEntityApproved(String tenantId, String principalEntityId) {
        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.ENTITY_SUBMITTED);
        registration.setPrincipalEntityId(principalEntityId);
        return registration;
    }

    @Transactional
    public TenantDltRegistration submitSenderId(String tenantId, String desiredSenderId) {
        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.ENTITY_APPROVED);
        registration.setDesiredSenderId(desiredSenderId);
        return registration;
    }

    @Transactional
    public TenantDltRegistration confirmSenderIdApproved(String tenantId, String approvedSenderId) {
        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.SENDER_ID_SUBMITTED);
        registration.setApprovedSenderId(approvedSenderId);
        return registration;
    }

    @Transactional
    public TenantDltRegistration submitTemplate(String tenantId, String templateText) {
        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.SENDER_ID_APPROVED);
        registration.setTemplateText(templateText);
        return registration;
    }

    @Transactional
    public TenantDltRegistration confirmTemplateApproved(String tenantId, String dltTemplateId) {
        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.TEMPLATE_SUBMITTED);
        registration.setDltTemplateId(dltTemplateId);
        return registration;
    }

    /** {@code exotelAccountSid}/{@code exotelApiKey}/{@code exotelApiToken}/{@code exotelSubdomain}
     * null together means "use the platform's own shared Exotel account" -- the "real friction is
     * the paperwork, not the vendor account" path this whole flow exists for. Supplying all four
     * means the tenant is also bringing their own Exotel account, on top of their own DLT
     * registration -- full BYOC, same as connecting directly through
     * {@link TenantTelephonyCredentialService#connect}, just arrived at via this guided flow.
     *
     * <p>Always activates against {@link TelephonyCredentialProvider#EXOTEL}; see
     * {@link #activate(String, TelephonyCredentialProvider, String, String, String, String)} to
     * activate against {@link TelephonyCredentialProvider#KALEYRA} instead. */
    @Transactional
    public TenantDltRegistration activate(
            String tenantId,
            String exotelAccountSid,
            String exotelApiKey,
            String exotelApiToken,
            String exotelSubdomain
    ) {
        return activate(tenantId, TelephonyCredentialProvider.EXOTEL, exotelAccountSid, exotelApiKey, exotelApiToken, exotelSubdomain);
    }

    /** Same shape as {@link #activate(String, String, String, String, String)}, generalized to let
     * a tenant activate their approved DLT registration against
     * {@link TelephonyCredentialProvider#HOLOS_GATEWAY} (the default), {@link
     * TelephonyCredentialProvider#KALEYRA}, or (dormant, kept for a tenant already on it)
     * {@link TelephonyCredentialProvider#EXOTEL} -- DLT sender-id/entity/template registration is
     * a TRAI requirement tied to the tenant's brand, not to a specific vendor account, so which
     * provider actually sends is a separate choice. {@code accountSid}/{@code apiKey}/
     * {@code apiToken}/{@code subdomain} null together means "use the platform's own shared
     * account for the chosen provider"; supplying {@code accountSid} brings the tenant's own
     * account for that provider instead. Once activated, {@code MarketRoutedSmsProviderPort}
     * routes this tenant's India SMS through whichever provider was chosen here (see
     * {@code TenantTelephonyCredentialResolver#hasKaleyraConnected}/
     * {@code #hasHolosGatewayConnected}). */
    @Transactional
    public TenantDltRegistration activate(
            String tenantId,
            TelephonyCredentialProvider provider,
            String accountSid,
            String apiKey,
            String apiToken,
            String subdomain
    ) {
        TelephonyCredentialProvider effectiveProvider = provider == null ? TelephonyCredentialProvider.HOLOS_GATEWAY : provider;
        if (effectiveProvider != TelephonyCredentialProvider.EXOTEL
                && effectiveProvider != TelephonyCredentialProvider.KALEYRA
                && effectiveProvider != TelephonyCredentialProvider.HOLOS_GATEWAY) {
            throw new IllegalArgumentException(
                    "DLT registration can only activate against HOLOS_GATEWAY, EXOTEL, or KALEYRA, got: " + effectiveProvider);
        }

        TenantDltRegistration registration = require(tenantId);
        registration.requireStatus(DltRegistrationStatus.TEMPLATE_APPROVED);

        boolean bringsOwnAccount = accountSid != null && !accountSid.isBlank();
        if (bringsOwnAccount && effectiveProvider == TelephonyCredentialProvider.KALEYRA) {
            // Kaleyra has one secret (its api-key), not Exotel's/the gateway's separate
            // api-key/api-token pair -- TenantTelephonyCredential.authToken is where that single
            // secret belongs (see TenantTelephonyCredentialResolver.kaleyraFor), so it is the
            // `apiKey` param that maps to the authToken slot here, not `apiToken`.
            credentialService.connect(
                    tenantId, effectiveProvider,
                    accountSid, apiKey, null, null, subdomain,
                    registration.getApprovedSenderId(), registration.getPrincipalEntityId(), registration.getDltTemplateId(),
                    // No Authentication available in this service -- AuthenticatedActor.resolve(null, ...)
                    // falls through to this fixed, honest description of the real code path rather than
                    // threading Authentication through the whole DLT registration call chain for it.
                    null, "dlt-registration"
            );
        } else if (bringsOwnAccount) {
            credentialService.connect(
                    tenantId, effectiveProvider,
                    accountSid, apiToken, apiKey, null, subdomain,
                    registration.getApprovedSenderId(), registration.getPrincipalEntityId(), registration.getDltTemplateId(),
                    null, "dlt-registration"
            );
        } else if (effectiveProvider == TelephonyCredentialProvider.KALEYRA) {
            credentialService.connectPlatformManagedKaleyra(
                    tenantId,
                    registration.getApprovedSenderId(), registration.getPrincipalEntityId(), registration.getDltTemplateId()
            );
        } else if (effectiveProvider == TelephonyCredentialProvider.EXOTEL) {
            credentialService.connectPlatformManagedExotel(
                    tenantId,
                    registration.getApprovedSenderId(), registration.getPrincipalEntityId(), registration.getDltTemplateId()
            );
        } else {
            credentialService.connectPlatformManagedHolosGateway(
                    tenantId,
                    registration.getApprovedSenderId(), registration.getPrincipalEntityId(), registration.getDltTemplateId()
            );
        }

        registration.markActive();
        return registration;
    }

    public TenantDltRegistration find(String tenantId) {
        return require(tenantId);
    }

    @Transactional
    public TenantDltRegistration importApproved(
            String tenantId, DltPlatform platform, String companyName, String gstNumber, String panNumber,
            String signatory, String principalEntityId, String senderId, String templateId, String templateText
    ) {
        if (repository.findByTenantId(tenantId).isPresent()) {
            throw new DltRegistrationStateException("This workspace already has a DLT registration");
        }
        TenantDltRegistration registration = new TenantDltRegistration(
                tenantId, platform, companyName, gstNumber, panNumber, signatory);
        registration.importApproved(principalEntityId, senderId, templateId, templateText);
        return repository.save(registration);
    }

    private TenantDltRegistration require(String tenantId) {
        return repository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No DLT registration for tenant: " + tenantId));
    }
}
