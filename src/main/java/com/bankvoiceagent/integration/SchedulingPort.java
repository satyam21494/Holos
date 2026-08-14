package com.bankvoiceagent.integration;

import java.time.Instant;
import java.util.List;

/**
 * Appointment and dispatch boundary, shared by consumer services, healthcare, hotels, telecom, and
 * utilities field work.
 */
public interface SchedulingPort {

    List<AppointmentSlot> findAvailableSlots(String tenantId, String serviceType, Instant from, Instant to);

    AppointmentResult book(AppointmentRequest request);

    AppointmentResult cancel(String tenantId, String appointmentId);

    String providerName();
}
