package com.holos.integration;

public record AppointmentRequest(
        String tenantId,
        String customerReference,
        String slotId,
        String serviceType,
        String notes
) {
}
