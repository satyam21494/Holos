package com.holos.integration;

public record AppointmentRequest(
        String tenantId,
        String customerReference,
        String slotId,
        String serviceType,
        String notes,
        /** Optional. Required by providers that email the invitee (Calendly). */
        String customerEmail
) {
    public AppointmentRequest(String tenantId, String customerReference, String slotId, String serviceType, String notes) {
        this(tenantId, customerReference, slotId, serviceType, notes, null);
    }
}
