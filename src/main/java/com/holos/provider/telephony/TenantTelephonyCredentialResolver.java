package com.holos.provider.telephony;

import com.holos.config.AgentProperties;
import org.springframework.stereotype.Component;

/**
 * The one place that decides "this tenant's own credentials, or the platform's" -- every caller
 * that used to read {@code AgentProperties.getVoice().getTwilio()/getExotel()} directly for a
 * tenant-scoped operation should go through here instead, so the fallback logic lives in exactly
 * one place rather than being reimplemented per call site.
 *
 * <p>Falls back to the platform-default credentials from {@link AgentProperties} when a tenant
 * has not configured their own -- not every tenant will bring their own Twilio/Exotel account,
 * and the platform default is what keeps the existing shared-credential behavior working for
 * everyone who doesn't.
 */
@Component
public class TenantTelephonyCredentialResolver {

    private final TenantTelephonyCredentialRepository repository;
    private final AgentProperties properties;

    public TenantTelephonyCredentialResolver(TenantTelephonyCredentialRepository repository, AgentProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public ResolvedTwilioCredentials twilioFor(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.TWILIO)
                .map(credential -> new ResolvedTwilioCredentials(
                        credential.getAccountSid(), credential.getAuthToken(), credential.getFromNumber(),
                        credential.getCredentialSource()))
                .orElseGet(() -> {
                    AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
                    return new ResolvedTwilioCredentials(
                            twilio.getAccountSid(), twilio.getAuthToken(), twilio.getFromNumber(),
                            TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT);
                });
    }

    public ResolvedExotelCredentials exotelFor(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.EXOTEL)
                .map(credential -> new ResolvedExotelCredentials(
                        credential.getAccountSid(),
                        credential.getApiKey(),
                        credential.getAuthToken(),
                        credential.getSubdomain(),
                        credential.getSmsSenderId(),
                        credential.getSmsDltEntityId(),
                        credential.getSmsDltTemplateId(),
                        credential.getCredentialSource()
                ))
                .orElseGet(() -> {
                    AgentProperties.Exotel exotel = properties.getVoice().getExotel();
                    return new ResolvedExotelCredentials(
                            exotel.getAccountSid(),
                            exotel.getApiKey(),
                            exotel.getApiToken(),
                            exotel.getSubdomain(),
                            exotel.getSmsSenderId(),
                            exotel.getSmsDltEntityId(),
                            exotel.getSmsDltTemplateId(),
                            TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT
                    );
                });
    }

    public ResolvedKaleyraCredentials kaleyraFor(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.KALEYRA)
                .map(credential -> new ResolvedKaleyraCredentials(
                        credential.getAccountSid(),
                        credential.getAuthToken(),
                        credential.getSubdomain(),
                        credential.getSmsSenderId(),
                        credential.getSmsDltEntityId(),
                        credential.getSmsDltTemplateId(),
                        credential.getCredentialSource()
                ))
                .orElseGet(() -> {
                    AgentProperties.Kaleyra kaleyra = properties.getVoice().getKaleyra();
                    return new ResolvedKaleyraCredentials(
                            kaleyra.getSid(),
                            kaleyra.getApiKey(),
                            kaleyra.getDomain(),
                            kaleyra.getSmsSenderId(),
                            kaleyra.getSmsDltEntityId(),
                            kaleyra.getSmsDltTemplateId(),
                            TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT
                    );
                });
    }

    public ResolvedHolosGatewayCredentials holosGatewayFor(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.HOLOS_GATEWAY)
                .map(credential -> new ResolvedHolosGatewayCredentials(
                        credential.getAccountSid(),
                        credential.getApiKey(),
                        credential.getAuthToken(),
                        credential.getSubdomain(),
                        credential.getSmsSenderId(),
                        credential.getSmsDltEntityId(),
                        credential.getSmsDltTemplateId(),
                        credential.getCredentialSource()
                ))
                .orElseGet(() -> {
                    AgentProperties.HolosGateway gateway = properties.getVoice().getHolosGateway();
                    return new ResolvedHolosGatewayCredentials(
                            gateway.getAccountId(),
                            gateway.getApiKey(),
                            gateway.getApiToken(),
                            gateway.getBaseHost(),
                            gateway.getSmsSenderId(),
                            gateway.getSmsDltEntityId(),
                            gateway.getSmsDltTemplateId(),
                            TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT
                    );
                });
    }

    public ResolvedPlivoCredentials plivoFor(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.PLIVO)
                .map(credential -> new ResolvedPlivoCredentials(
                        credential.getAccountSid(), credential.getAuthToken(), credential.getCredentialSource()))
                .orElseGet(() -> {
                    AgentProperties.Plivo plivo = properties.getVoice().getPlivo();
                    return new ResolvedPlivoCredentials(
                            plivo.getAuthId(), plivo.getAuthToken(), TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT);
                });
    }

    /** Whether this India tenant has connected their own or a platform-managed Kaleyra account --
     * the switch {@code MarketRoutedSmsProviderPort} uses to decide Kaleyra vs. Exotel for a given
     * India tenant's SMS, since "Keep Kaleyra for SMS/DLT with exotel" made both valid options
     * rather than one replacing the other. Absent any connected Kaleyra row, every India tenant
     * keeps going through Exotel exactly as before -- this is additive, not a default change. */
    public boolean hasKaleyraConnected(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.KALEYRA)
                .isPresent();
    }

    /** Whether this India tenant has connected their own Holos-gateway credential row (as opposed
     * to riding the platform's shared default) -- {@code holosGatewayFor} already falls back
     * correctly either way, so this only matters for a caller that needs to know which case it's
     * in (e.g. to decide whether to meter a send), not for {@code MarketRoutedSmsProviderPort}'s
     * own routing, which always resolves through {@link #holosGatewayFor} once Kaleyra isn't
     * connected. */
    public boolean hasHolosGatewayConnected(String tenantId) {
        return repository.findByTenantIdAndProviderAndEnabledTrue(tenantId, TelephonyCredentialProvider.HOLOS_GATEWAY)
                .isPresent();
    }
}
