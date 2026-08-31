package com.holos.provider.telephony;

import com.holos.config.AgentProperties;
import com.holos.security.AuthenticatedActor;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantTelephonyCredentialService {

    private final TenantTelephonyCredentialRepository repository;
    private final TwilioSubaccountClient twilioSubaccountClient;
    private final PlivoSubaccountClient plivoSubaccountClient;
    private final AgentProperties properties;

    public TenantTelephonyCredentialService(
            TenantTelephonyCredentialRepository repository,
            TwilioSubaccountClient twilioSubaccountClient,
            PlivoSubaccountClient plivoSubaccountClient,
            AgentProperties properties
    ) {
        this.repository = repository;
        this.twilioSubaccountClient = twilioSubaccountClient;
        this.plivoSubaccountClient = plivoSubaccountClient;
        this.properties = properties;
    }

    /** Create-or-replace, scoped to (tenant, provider) -- the real unique constraint enforces
     * this even if a caller races the check. Same {@code flush()}-between-delete-and-insert
     * discipline {@code CrmConnectionService.connect} already established: without it Hibernate
     * can defer the DELETE past the INSERT within the same transaction and trip the unique
     * constraint against a row that, mid-transaction, still exists.
     *
     * <p>Always {@link TelephonyCredentialSource#TENANT_PROVIDED} -- this is the "tenant typed
     * their own credentials in" path. See {@link #provisionTwilioSubaccount} for the other one. */
    @Transactional
    public TenantTelephonyCredential connect(
            String tenantId,
            TelephonyCredentialProvider provider,
            String accountSid,
            String authToken,
            String apiKey,
            String fromNumber,
            String subdomain,
            String smsSenderId,
            String smsDltEntityId,
            String smsDltTemplateId,
            Authentication authentication,
            String rotatedByFallback
    ) {
        // Checked before building the entity so a missing PROVIDER_CREDENTIAL_ENCRYPTION_KEY is
        // reported as itself. Left to the JPA converter it becomes a JpaSystemException and reaches
        // the caller as a bare 500 with no hint that one environment variable is the whole problem.
        EncryptedCredentialConverter.ensureConfigured();
        return replace(tenantId, provider, new TenantTelephonyCredential(
                tenantId, provider, accountSid, authToken, apiKey, fromNumber,
                resolveSubdomain(provider, subdomain), smsSenderId, smsDltEntityId, smsDltTemplateId,
                TelephonyCredentialSource.TENANT_PROVIDED
        ), AuthenticatedActor.resolve(authentication, rotatedByFallback));
    }

    /** The "zero burden on the tenant" path: creates a real Twilio Subaccount under the
     * platform's own master account ({@link TwilioSubaccountClient}, authenticated with the
     * platform-level {@code agent.voice.twilio.account-sid}/{@code auth-token} -- never a
     * tenant's own credentials, since none exist yet at this point) and stores the result as
     * {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT}. That source tag is what
     * makes every SMS sent against it get metered back to the tenant in
     * {@code TwilioSmsClient.send} -- Holos is the one paying Twilio for this account, so usage
     * against it must never go unbilled. */
    @Transactional
    public TenantTelephonyCredential provisionTwilioSubaccount(String tenantId, String friendlyName) {
        TwilioSubaccount subaccount = twilioSubaccountClient.createSubaccount(
                friendlyName == null || friendlyName.isBlank() ? tenantId : friendlyName);
        return replace(tenantId, TelephonyCredentialProvider.TWILIO, new TenantTelephonyCredential(
                tenantId, TelephonyCredentialProvider.TWILIO, subaccount.sid(), subaccount.authToken(),
                null, null, null, null, null, null,
                TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT
        ), "platform");
    }

    /** The India equivalent of {@link #provisionTwilioSubaccount}, reached only through
     * {@link TenantDltRegistrationService#activate} once a tenant's own DLT registration is
     * genuinely approved: uses the platform's own shared Exotel account
     * ({@code agent.voice.exotel.*}) but the tenant's *own* DLT-registered sender id/entity/
     * template, tagged {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} so
     * {@code ExotelSmsClient.send} meters every send back to the tenant -- Holos pays Exotel for
     * this account, so usage against it must never go unbilled, the same obligation a real Twilio
     * Subaccount carries. */
    @Transactional
    public TenantTelephonyCredential connectPlatformManagedExotel(
            String tenantId, String smsSenderId, String smsDltEntityId, String smsDltTemplateId
    ) {
        AgentProperties.Exotel platformExotel = properties.getVoice().getExotel();
        return replace(tenantId, TelephonyCredentialProvider.EXOTEL, new TenantTelephonyCredential(
                tenantId, TelephonyCredentialProvider.EXOTEL,
                platformExotel.getAccountSid(), platformExotel.getApiToken(), platformExotel.getApiKey(),
                null, platformExotel.getSubdomain(), smsSenderId, smsDltEntityId, smsDltTemplateId,
                TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT
        ), "platform");
    }

    /** The Holos in-house-gateway equivalent of {@link #connectPlatformManagedExotel}: uses the
     * platform's own shared gateway account ({@code agent.voice.holos-gateway.*}) but the
     * tenant's *own* DLT-registered sender id/entity/template, tagged {@link
     * TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} so {@code
     * HolosGatewaySmsClient.sendWithResult} meters every send back to the tenant. Reached through
     * {@link TenantDltRegistrationService#activate} once a tenant's DLT registration is approved
     * and no provider was explicitly chosen -- the default India SMS path since the decision to
     * move off Exotel. */
    @Transactional
    public TenantTelephonyCredential connectPlatformManagedHolosGateway(
            String tenantId, String smsSenderId, String smsDltEntityId, String smsDltTemplateId
    ) {
        AgentProperties.HolosGateway platformGateway = properties.getVoice().getHolosGateway();
        return replace(tenantId, TelephonyCredentialProvider.HOLOS_GATEWAY, new TenantTelephonyCredential(
                tenantId, TelephonyCredentialProvider.HOLOS_GATEWAY,
                platformGateway.getAccountId(), platformGateway.getApiToken(), platformGateway.getApiKey(),
                null, platformGateway.getBaseHost(), smsSenderId, smsDltEntityId, smsDltTemplateId,
                TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT
        ), "platform");
    }

    /** The Plivo equivalent of {@link #provisionTwilioSubaccount}: creates a real Plivo Subaccount
     * under the platform's own master account ({@link PlivoSubaccountClient}, authenticated with
     * {@code agent.voice.plivo.auth-id}/{@code auth-token} — never a tenant's own credentials) and
     * stores the result as {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT}. Credential
     * storage only — see {@code TelephonyCredentialProvider}'s own javadoc for why live Plivo call
     * handling is deliberately not built yet. */
    @Transactional
    public TenantTelephonyCredential provisionPlivoSubaccount(String tenantId, String name) {
        PlivoSubaccount subaccount = plivoSubaccountClient.createSubaccount(
                name == null || name.isBlank() ? tenantId : name);
        return replace(tenantId, TelephonyCredentialProvider.PLIVO, new TenantTelephonyCredential(
                tenantId, TelephonyCredentialProvider.PLIVO, subaccount.authId(), subaccount.authToken(),
                null, null, null, null, null, null,
                TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT
        ), "platform");
    }

    /** The Kaleyra equivalent of {@link #connectPlatformManagedExotel}: uses the platform's own
     * shared Kaleyra account ({@code agent.voice.kaleyra.*}) but the tenant's *own* DLT-registered
     * sender id/entity/template, tagged {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT}
     * so {@code KaleyraSmsClient.send} meters every send back to the tenant — Holos pays Kaleyra for
     * this account, so usage against it must never go unbilled, the same obligation a real Twilio
     * Subaccount or the Exotel platform-managed path carries. Reached only through
     * {@link TenantDltRegistrationService#activate} once a tenant chooses Kaleyra. */
    @Transactional
    public TenantTelephonyCredential connectPlatformManagedKaleyra(
            String tenantId, String smsSenderId, String smsDltEntityId, String smsDltTemplateId
    ) {
        AgentProperties.Kaleyra platformKaleyra = properties.getVoice().getKaleyra();
        return replace(tenantId, TelephonyCredentialProvider.KALEYRA, new TenantTelephonyCredential(
                tenantId, TelephonyCredentialProvider.KALEYRA,
                platformKaleyra.getSid(), platformKaleyra.getApiKey(), null,
                null, platformKaleyra.getDomain(), smsSenderId, smsDltEntityId, smsDltTemplateId,
                TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT
        ), "platform");
    }

    public Optional<TenantTelephonyCredential> find(String tenantId, TelephonyCredentialProvider provider) {
        return repository.findByTenantIdAndProvider(tenantId, provider);
    }

    public List<TenantTelephonyCredential> list(String tenantId) {
        return repository.findByTenantIdOrderByCreatedAtAsc(tenantId);
    }

    @Transactional
    public void disconnect(String tenantId, TelephonyCredentialProvider provider) {
        TenantTelephonyCredential credential = repository.findByTenantIdAndProvider(tenantId, provider)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No " + provider + " credential for tenant: " + tenantId));
        repository.delete(credential);
    }

    private TenantTelephonyCredential replace(
            String tenantId, TelephonyCredentialProvider provider, TenantTelephonyCredential replacement,
            String actor
    ) {
        Instant now = Instant.now();
        repository.findByTenantIdAndProvider(tenantId, provider).ifPresent(existing -> {
            // C4: a real rotation, not just a fresh connect -- preserve when this credential was
            // first connected and stamp who/when just rotated it, before the old row is gone.
            replacement.preserveOriginalCreatedAt(existing.getCreatedAt());
            replacement.markRotated(now, actor);
            repository.delete(existing);
            repository.flush();
        });
        return repository.save(replacement);
    }

    private String resolveSubdomain(TelephonyCredentialProvider provider, String subdomain) {
        // Same defaults Exotel/Kaleyra's own dashboards and this codebase's platform-level config
        // use -- an unset subdomain must not resolve to a literal "https://null" base URL at send
        // time.
        if (subdomain != null && !subdomain.isBlank()) {
            return subdomain;
        }
        return switch (provider) {
            case EXOTEL -> "api.in.exotel.com";
            case KALEYRA -> "api.in.kaleyra.io";
            case HOLOS_GATEWAY -> properties.getVoice().getHolosGateway().getBaseHost();
            default -> subdomain;
        };
    }
}
