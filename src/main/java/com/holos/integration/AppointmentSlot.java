package com.holos.integration;

import java.time.Instant;

public record AppointmentSlot(String slotId, Instant startsAt, Instant endsAt, String resourceName) {
}
