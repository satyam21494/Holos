package com.holos.provider.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TenantDltRegistrationTest {

    @Test
    void constructingStartsAtEntitySubmittedNeverNotStarted() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");

        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.ENTITY_SUBMITTED);
    }

    @Test
    void theFullHappyPathAdvancesThroughEveryStepInOrder() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.AIRTEL_SMARTPING, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");

        registration.setPrincipalEntityId("PE12345");
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.ENTITY_APPROVED);

        registration.setDesiredSenderId("ACMEUT");
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.SENDER_ID_SUBMITTED);

        registration.setApprovedSenderId("ACMEUT");
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.SENDER_ID_APPROVED);

        registration.setTemplateText("Your OTP is {#var#}");
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.TEMPLATE_SUBMITTED);

        registration.setDltTemplateId("TPL98765");
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.TEMPLATE_APPROVED);

        registration.markActive();
        assertThat(registration.getStatus()).isEqualTo(DltRegistrationStatus.ACTIVE);
    }

    @Test
    void skippingAStepIsRejected() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");

        // Entity not yet approved -- submitting a sender id now is a real-world impossibility
        // (Exotel/the DLT platform would reject it), and requireStatus is what a real caller
        // (TenantDltRegistrationService) checks before even reaching setDesiredSenderId.
        registration.requireStatus(DltRegistrationStatus.ENTITY_SUBMITTED);

        assertThatThrownBy(() -> registration.requireStatus(DltRegistrationStatus.ENTITY_APPROVED))
                .isInstanceOf(DltRegistrationStateException.class);
    }

    @Test
    void movingBackwardIsRejectedEvenIfCalledDirectly() {
        TenantDltRegistration registration = new TenantDltRegistration(
                "acme-dlt", DltPlatform.JIO_TRUECONNECT, "Acme Utilities", "22AAAAA0000A1Z5", "AAAAA0000A", "Jane Doe");
        registration.setPrincipalEntityId("PE12345");

        assertThatThrownBy(() -> registration.advanceTo(DltRegistrationStatus.ENTITY_SUBMITTED))
                .isInstanceOf(DltRegistrationStateException.class)
                .hasMessageContaining("only moves forward");
    }
}
