package com.holos.provider.telephony;

import com.holos.config.AgentProperties;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantTelephonyCredentialService {

    private final TenantTelephonyCredentialRepository repository;
    private final TwilioSubaccountClient twilioSubaccountClient;
    private final AgentProperties properties;

    public TenantTelephonyCredentialService(
            TenantTelephonyCredentialRepository repository,
            TwilioSubaccountClient twilioSubaccountClient,
            AgentProperties properties
    ) {
        this.repository = repository;
        this.twilioSubaccountClient = twilioSubaccountClient;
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
            String smsDltTemplateId
    ) {
        return replace(tenantId, provider, new TenantTelephonyCredential(
                tenantId, provider, accountSid, authToken, apiKey, fromNumber,
                resolveSubdomain(provider, subdomain), smsSenderId, smsDltEntityId, smsDltTemplateId,
                TelephonyCredentialSource.TENANT_PROVIDED
        ));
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
        ));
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
        ));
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
            String tenantId, TelephonyCredentialProvider provider, TenantTelephonyCredential replacement
    ) {
        repository.findByTenantIdAndProvider(tenantId, provider).ifPresent(existing -> {
            repository.delete(existing);
            repository.flush();
        });
        return repository.save(replacement);
    }

    private String resolveSubdomain(TelephonyCredentialProvider provider, String subdomain) {
        // Same default Exotel's own dashboard and this codebase's platform-level config both use
        // (see application.yml's EXOTEL_SUBDOMAIN default) -- an unset subdomain must not resolve
        // to a literal "https://null" base URL at send time.
        return provider == TelephonyCredentialProvider.EXOTEL && (subdomain == null || subdomain.isBlank())
                ? "api.in.exotel.com"
                : subdomain;
    }
}
