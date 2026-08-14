package com.bankvoiceagent.integration;

import java.time.Instant;

public record AppointmentResult(
        boolean successful,
        String appointmentId,
        Instant startsAt,
        String message
) {

    public static AppointmentResult booked(String appointmentId, Instant startsAt) {
        return new AppointmentResult(true, appointmentId, startsAt, "Appointment confirmed.");
    }

    public static AppointmentResult failed(String message) {
        return new AppointmentResult(false, null, null, message);
    }
}
