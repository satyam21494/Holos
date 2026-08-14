package com.bankvoiceagent.integration;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default scheduling adapter. Offers hourly slots in the requested window and holds bookings in
 * memory, which is enough to exercise the booking conversation end to end without a vendor.
 */
@Component
@ConditionalOnProperty(name = "agent.integration.scheduling.provider", havingValue = "memory", matchIfMissing = true)
public class InMemorySchedulingAdapter implements SchedulingPort {

    private static final int MAX_SLOTS = 8;

    private final Map<String, AppointmentRequest> booked = new ConcurrentHashMap<>();
    private final Map<String, Instant> bookedStart = new ConcurrentHashMap<>();

    @Override
    public List<AppointmentSlot> findAvailableSlots(
            String tenantId,
            String serviceType,
            Instant from,
            Instant to
    ) {
        List<AppointmentSlot> slots = new ArrayList<>();
        Instant cursor = from;
        while (cursor.isBefore(to) && slots.size() < MAX_SLOTS) {
            Instant end = cursor.plus(Duration.ofHours(1));
            slots.add(new AppointmentSlot(
                    "slot_" + tenantId + "_" + cursor.getEpochSecond(),
                    cursor,
                    end,
                    "Technician"
            ));
            cursor = end;
        }
        return List.copyOf(slots);
    }

    @Override
    public AppointmentResult book(AppointmentRequest request) {
        if (request.slotId() == null || request.slotId().isBlank()) {
            return AppointmentResult.failed("A slot is required.");
        }
        if (booked.values().stream().anyMatch(existing -> existing.slotId().equals(request.slotId()))) {
            return AppointmentResult.failed("That slot has already been taken.");
        }
        String id = "apt_" + UUID.randomUUID();
        booked.put(id, request);
        Instant startsAt = Instant.now().plus(Duration.ofDays(1));
        bookedStart.put(id, startsAt);
        return AppointmentResult.booked(id, startsAt);
    }

    @Override
    public AppointmentResult cancel(String tenantId, String appointmentId) {
        AppointmentRequest existing = booked.get(appointmentId);
        if (existing == null) {
            return AppointmentResult.failed("Appointment not found.");
        }
        if (!existing.tenantId().equals(tenantId)) {
            // Never let one tenant cancel another tenant's appointment.
            return AppointmentResult.failed("Appointment not found.");
        }
        booked.remove(appointmentId);
        bookedStart.remove(appointmentId);
        return new AppointmentResult(true, appointmentId, null, "Appointment cancelled.");
    }

    @Override
    public String providerName() {
        return "memory";
    }

    public Optional<AppointmentRequest> appointment(String appointmentId) {
        return Optional.ofNullable(booked.get(appointmentId));
    }
}
