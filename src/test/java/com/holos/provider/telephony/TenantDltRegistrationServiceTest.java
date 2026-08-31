package com.holos.provider.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TenantDltRegistrationServiceTest {

    private final TenantDltRegistrationRepository repository = mock(TenantDltRegistrationRepository.class);
    private final TenantTelephonyCredentialService credentialService = mock(TenantTelephonyCredentialService.class);
    private final TenantDltRegistrationService service =
            new TenantDltRegistrationService(repository, credentialService);

    @BeforeEach
    void stubSaveToReturnItsArgument() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void startingTwiceForTheSameTenantIsRejected() {
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(mock(TenantDltRegistration.class)));

        assertThatThrownBy(() -> service.start(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe"))
                .isInstanceOf(DltRegistrationStateException.class);
    }

    @Test
    void confirmingAStepForATenantWithNoRegistrationIs404Equivalent() {
        when(repository.findByTenantId("no-such-tenant")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmEntityApproved("no-such-tenant", "PE1"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void activatingWithNoExotelAccountSuppliedUsesThePlatformManagedPath() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connectPlatformManagedExotel(any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        TenantDltRegistration result = service.activate("acme-dlt", null, null, null, null);

        verify(credentialService).connectPlatformManagedExotel(
                eq("acme-dlt"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"));
        verify(credentialService, never()).connect(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertThat(result.getStatus()).isEqualTo(DltRegistrationStatus.ACTIVE);
    }

    @Test
    void activatingWithAnExotelAccountSuppliedUsesTheTenantProvidedPathInstead() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connect(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        service.activate("acme-dlt", "EXtenant", "tenant-key", "tenant-token", "api.in.exotel.com");

        verify(credentialService).connect(
                eq("acme-dlt"), eq(TelephonyCredentialProvider.EXOTEL), eq("EXtenant"), eq("tenant-token"),
                eq("tenant-key"), eq(null), eq("api.in.exotel.com"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"),
                eq(null), eq("dlt-registration"));
        verify(credentialService, never()).connectPlatformManagedExotel(any(), any(), any(), any());
    }

    @Test
    void activatingAgainstKaleyraWithNoAccountSuppliedUsesThePlatformManagedKaleyraPath() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connectPlatformManagedKaleyra(any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        TenantDltRegistration result = service.activate(
                "acme-dlt", TelephonyCredentialProvider.KALEYRA, null, null, null, null);

        verify(credentialService).connectPlatformManagedKaleyra(
                eq("acme-dlt"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"));
        verify(credentialService, never()).connectPlatformManagedExotel(any(), any(), any(), any());
        verify(credentialService, never()).connect(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertThat(result.getStatus()).isEqualTo(DltRegistrationStatus.ACTIVE);
    }

    @Test
    void activatingAgainstKaleyraWithAnAccountSuppliedUsesTheTenantProvidedPathInstead() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connect(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        service.activate("acme-dlt", TelephonyCredentialProvider.KALEYRA, "KLtenant", "tenant-apikey", null, "api.in.kaleyra.io");

        verify(credentialService).connect(
                eq("acme-dlt"), eq(TelephonyCredentialProvider.KALEYRA), eq("KLtenant"), eq("tenant-apikey"),
                eq(null), eq(null), eq("api.in.kaleyra.io"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"),
                eq(null), eq("dlt-registration"));
        verify(credentialService, never()).connectPlatformManagedKaleyra(any(), any(), any(), any());
    }

    @Test
    void activatingWithNoProviderAndNoAccountSuppliedDefaultsToThePlatformManagedHolosGatewayPath() {
        // The general (provider-parameterized) overload defaults to HOLOS_GATEWAY when no
        // provider is given -- the decision to move off Exotel as the default India SMS vendor.
        // The Exotel-specific 5-arg convenience overload (see the test above) still always passes
        // EXOTEL explicitly and is unaffected by this default.
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connectPlatformManagedHolosGateway(any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        TenantDltRegistration result = service.activate("acme-dlt", null, null, null, null, null);

        verify(credentialService).connectPlatformManagedHolosGateway(
                eq("acme-dlt"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"));
        verify(credentialService, never()).connectPlatformManagedExotel(any(), any(), any(), any());
        verify(credentialService, never()).connectPlatformManagedKaleyra(any(), any(), any(), any());
        assertThat(result.getStatus()).isEqualTo(DltRegistrationStatus.ACTIVE);
    }

    @Test
    void activatingAgainstTheHolosGatewayWithAnAccountSuppliedUsesTheTenantProvidedPathInstead() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));
        when(credentialService.connect(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(mock(TenantTelephonyCredential.class));

        service.activate("acme-dlt", TelephonyCredentialProvider.HOLOS_GATEWAY,
                "HGtenant", "tenant-key", "tenant-token", "sms-gateway.holos.internal");

        verify(credentialService).connect(
                eq("acme-dlt"), eq(TelephonyCredentialProvider.HOLOS_GATEWAY), eq("HGtenant"), eq("tenant-token"),
                eq("tenant-key"), eq(null), eq("sms-gateway.holos.internal"), eq("ACMEUT"), eq("PE12345"), eq("TPL98765"),
                eq(null), eq("dlt-registration"));
        verify(credentialService, never()).connectPlatformManagedHolosGateway(any(), any(), any(), any());
    }

    @Test
    void activatingAgainstAnUnsupportedProviderIsRejected() {
        TenantDltRegistration registration = readyToActivate();
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));

        assertThatThrownBy(() -> service.activate("acme-dlt", TelephonyCredentialProvider.TWILIO, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void activatingBeforeTemplateApprovalIsRejected() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");
        when(repository.findByTenantId("acme-dlt")).thenReturn(Optional.of(registration));

        assertThatThrownBy(() -> service.activate("acme-dlt", null, null, null, null))
                .isInstanceOf(DltRegistrationStateException.class);
        verify(credentialService, never()).connectPlatformManagedExotel(any(), any(), any(), any());
    }

    private TenantDltRegistration readyToActivate() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");
        registration.setPrincipalEntityId("PE12345");
        registration.setDesiredSenderId("ACMEUT");
        registration.setApprovedSenderId("ACMEUT");
        registration.setTemplateText("Your OTP is {#var#}");
        registration.setDltTemplateId("TPL98765");
        return registration;
    }
}
