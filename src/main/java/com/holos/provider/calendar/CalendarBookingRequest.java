package com.holos.provider.calendar;

public record CalendarBookingRequest(
        String customerReference,
        String slotId,
        String serviceType,
        String notes,
        String customerEmail
) {
}
