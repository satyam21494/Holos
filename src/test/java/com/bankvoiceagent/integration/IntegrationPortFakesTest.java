package com.bankvoiceagent.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The default adapters exist so the platform runs end to end with no vendor configured. These pin
 * the behaviour downstream code is allowed to rely on — in particular that the fakes are themselves
 * tenant-safe, since a fake that leaks across tenants would hide a real bug in tests.
 */
class IntegrationPortFakesTest {

    @Test
    void crmContactsAreScopedByTenant() {
        InMemoryCrmAdapter crm = new InMemoryCrmAdapter();
        crm.seed("alpha-bank", new CrmContact("cust-1", "Alex", "en-IN", "*****4567"));

        assertThat(crm.findByCustomerReference("alpha-bank", "cust-1")).isPresent();
        assertThat(crm.findByCustomerReference("beta-bank", "cust-1")).isEmpty();
    }

    @Test
    void crmRecordsAnInteractionAndReturnsItsReference() {
        InMemoryCrmAdapter crm = new InMemoryCrmAdapter();

        String id = crm.recordInteraction(new CrmInteraction(
                "alpha-bank", "cust-1", "call-1", "VOICE", "resolved", "Balance provided", Instant.now()));

        assertThat(crm.interaction(id)).get().extracting(CrmInteraction::tenantId).isEqualTo("alpha-bank");
    }

    @Test
    void ticketingRefusesATicketWithNoTenant() {
        InMemoryTicketingAdapter ticketing = new InMemoryTicketingAdapter();

        TicketResult result = ticketing.createTicket(
                new TicketRequest("", "cust-1", "call-1", "Issue", "Description", "NORMAL"));

        assertThat(result.created()).isFalse();
    }

    @Test
    void schedulingOffersSlotsInTheRequestedWindow() {
        InMemorySchedulingAdapter scheduling = new InMemorySchedulingAdapter();
        Instant from = Instant.parse("2026-09-01T09:00:00Z");

        List<AppointmentSlot> slots = scheduling.findAvailableSlots(
                "metro-water", "meter_reading", from, from.plus(Duration.ofHours(4)));

        assertThat(slots).hasSize(4);
        assertThat(slots.get(0).startsAt()).isEqualTo(from);
    }

    @Test
    void schedulingWillNotDoubleBookASlot() {
        InMemorySchedulingAdapter scheduling = new InMemorySchedulingAdapter();
        AppointmentRequest request = new AppointmentRequest(
                "metro-water", "cust-1", "slot-1", "meter_reading", null);

        assertThat(scheduling.book(request).successful()).isTrue();
        assertThat(scheduling.book(request).successful()).isFalse();
    }

    @Test
    void oneTenantCannotCancelAnotherTenantsAppointment() {
        InMemorySchedulingAdapter scheduling = new InMemorySchedulingAdapter();
        AppointmentResult booked = scheduling.book(new AppointmentRequest(
                "metro-water", "cust-1", "slot-1", "meter_reading", null));

        AppointmentResult stolen = scheduling.cancel("rival-utility", booked.appointmentId());

        assertThat(stolen.successful()).isFalse();
        assertThat(scheduling.appointment(booked.appointmentId())).isPresent();
    }

    @Test
    void notificationsRequireAnApprovedTemplate() {
        LoggingNotificationAdapter notifications = new LoggingNotificationAdapter();

        // A model must never be able to compose the body of an outbound message.
        assertThat(notifications.send(new NotificationRequest(
                "alpha-bank", "cust-1", "SMS", "", Map.of())).sent()).isFalse();
        assertThat(notifications.send(new NotificationRequest(
                "alpha-bank", "cust-1", "SMS", "appointment_confirmed", Map.of("when", "tomorrow"))).sent())
                .isTrue();
    }
}
