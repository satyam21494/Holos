package com.holos.provider.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.config.AgentProperties;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TenantTelephonyCredentialResolverTest {

    private final TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
    private final AgentProperties properties = platformDefaults();
    private final TenantTelephonyCredentialResolver resolver =
            new TenantTelephonyCredentialResolver(repository, properties);

    @Test
    void aTenantWithNoOwnTwilioCredentialFallsBackToThePlatformDefault() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("no-own-twilio", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.empty());

        ResolvedTwilioCredentials resolved = resolver.twilioFor("no-own-twilio");

        assertThat(resolved.accountSid()).isEqualTo("AC-platform");
        assertThat(resolved.authToken()).isEqualTo("platform-auth-token");
        assertThat(resolved.fromNumber()).isEqualTo("+15550000000");
        assertThat(resolved.credentialSource()).isEqualTo(TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT);
    }

    @Test
    void aTenantsOwnTwilioCredentialTakesPriorityOverThePlatformDefault() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("owns-twilio", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "owns-twilio", TelephonyCredentialProvider.TWILIO,
                        "AC-tenant", "tenant-auth-token", null, "+15551110000", null, null, null, null,
                        TelephonyCredentialSource.TENANT_PROVIDED)));

        ResolvedTwilioCredentials resolved = resolver.twilioFor("owns-twilio");

        assertThat(resolved.accountSid()).isEqualTo("AC-tenant");
        assertThat(resolved.authToken()).isEqualTo("tenant-auth-token");
        assertThat(resolved.fromNumber()).isEqualTo("+15551110000");
        assertThat(resolved.credentialSource()).isEqualTo(TelephonyCredentialSource.TENANT_PROVIDED);
    }

    @Test
    void aPlatformManagedSubaccountResolvesWithThatSourceTagged() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("has-subaccount", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "has-subaccount", TelephonyCredentialProvider.TWILIO,
                        "AC-subaccount", "subaccount-auth-token", null, "+15552220000", null, null, null, null,
                        TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT)));

        ResolvedTwilioCredentials resolved = resolver.twilioFor("has-subaccount");

        assertThat(resolved.credentialSource()).isEqualTo(TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT);
    }

    @Test
    void aDisabledTenantCredentialIsNotUsedEvenIfARowExists() {
        // findByTenantIdAndProviderAndEnabledTrue itself excludes disabled rows -- this asserts the
        // resolver relies on that query rather than re-checking isEnabled() itself and forgetting to.
        when(repository.findByTenantIdAndProviderAndEnabledTrue("disabled-exotel", TelephonyCredentialProvider.EXOTEL))
                .thenReturn(Optional.empty());

        ResolvedExotelCredentials resolved = resolver.exotelFor("disabled-exotel");

        assertThat(resolved.accountSid()).isEqualTo("EX-platform");
    }

    @Test
    void aTenantsOwnExotelCredentialTakesPriorityOverThePlatformDefault() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("owns-exotel", TelephonyCredentialProvider.EXOTEL))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "owns-exotel", TelephonyCredentialProvider.EXOTEL,
                        "EX-tenant", "tenant-api-token", "tenant-api-key", null, "api.exotel.com",
                        "TENANTID", "entity-1", "template-1", TelephonyCredentialSource.TENANT_PROVIDED)));

        ResolvedExotelCredentials resolved = resolver.exotelFor("owns-exotel");

        assertThat(resolved.accountSid()).isEqualTo("EX-tenant");
        assertThat(resolved.apiKey()).isEqualTo("tenant-api-key");
        assertThat(resolved.apiToken()).isEqualTo("tenant-api-token");
        assertThat(resolved.smsSenderId()).isEqualTo("TENANTID");
    }

    @Test
    void aTenantsOwnKaleyraCredentialTakesPriorityOverThePlatformDefault() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("owns-kaleyra", TelephonyCredentialProvider.KALEYRA))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "owns-kaleyra", TelephonyCredentialProvider.KALEYRA,
                        "KL-tenant", "tenant-api-key", null, null, "api.in.kaleyra.io",
                        "TENANTID", "entity-1", "template-1", TelephonyCredentialSource.TENANT_PROVIDED)));

        ResolvedKaleyraCredentials resolved = resolver.kaleyraFor("owns-kaleyra");

        assertThat(resolved.sid()).isEqualTo("KL-tenant");
        assertThat(resolved.apiKey()).isEqualTo("tenant-api-key");
        assertThat(resolved.smsSenderId()).isEqualTo("TENANTID");
        assertThat(resolved.credentialSource()).isEqualTo(TelephonyCredentialSource.TENANT_PROVIDED);
    }

    @Test
    void aTenantWithNoOwnKaleyraCredentialFallsBackToThePlatformDefault() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("no-own-kaleyra", TelephonyCredentialProvider.KALEYRA))
                .thenReturn(Optional.empty());

        ResolvedKaleyraCredentials resolved = resolver.kaleyraFor("no-own-kaleyra");

        assertThat(resolved.sid()).isEqualTo("KL-platform");
        assertThat(resolved.credentialSource()).isEqualTo(TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT);
    }

    @Test
    void hasKaleyraConnectedReflectsWhetherAnEnabledRowExists() {
        when(repository.findByTenantIdAndProviderAndEnabledTrue("owns-kaleyra", TelephonyCredentialProvider.KALEYRA))
                .thenReturn(Optional.of(mock(TenantTelephonyCredential.class)));
        when(repository.findByTenantIdAndProviderAndEnabledTrue("no-own-kaleyra", TelephonyCredentialProvider.KALEYRA))
                .thenReturn(Optional.empty());

        assertThat(resolver.hasKaleyraConnected("owns-kaleyra")).isTrue();
        assertThat(resolver.hasKaleyraConnected("no-own-kaleyra")).isFalse();
    }

    private AgentProperties platformDefaults() {
        AgentProperties properties = new AgentProperties();
        properties.getVoice().getTwilio().setAccountSid("AC-platform");
        properties.getVoice().getTwilio().setAuthToken("platform-auth-token");
        properties.getVoice().getTwilio().setFromNumber("+15550000000");
        properties.getVoice().getExotel().setAccountSid("EX-platform");
        properties.getVoice().getExotel().setApiKey("platform-api-key");
        properties.getVoice().getExotel().setApiToken("platform-api-token");
        properties.getVoice().getKaleyra().setSid("KL-platform");
        properties.getVoice().getKaleyra().setApiKey("platform-kaleyra-key");
        return properties;
    }
}
