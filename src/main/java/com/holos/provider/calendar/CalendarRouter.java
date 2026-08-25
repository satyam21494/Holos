package com.holos.provider.calendar;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CalendarRouter {
    private final CalendarConnectionRepository repository;
    private final GoogleCalendarClient google;
    private final CalendlyClient calendly;
    private final CalComClient calCom;
    private final EventPublisher events;
    private final String mode;

    public CalendarRouter(CalendarConnectionRepository repository, GoogleCalendarClient google,
                          CalendlyClient calendly, CalComClient calCom, EventPublisher events,
                          @Value("${agent.provider.calendar:mock}") String mode) {
        this.repository = repository; this.google = google; this.calendly = calendly; this.calCom = calCom;
        this.events = events; this.mode = mode;
    }

    public List<AppointmentSlot> findAvailableSlots(String tenantId, String serviceType, Instant from, Instant to) {
        if (!"tenant-routed".equalsIgnoreCase(mode)) return mockSlots(tenantId, serviceType, from, to);
        return client(tenantId).findAvailableSlots(connection(tenantId), serviceType, from, to);
    }

    public AppointmentResult book(AppointmentRequest request) {
        AppointmentResult result;
        if (!"tenant-routed".equalsIgnoreCase(mode)) {
            result = AppointmentResult.booked("mock_calendar_" + UUID.randomUUID(), Instant.now().plus(Duration.ofDays(1)));
        } else {
            result = client(request.tenantId()).book(connection(request.tenantId()), request);
        }
        if (result.successful()) events.publish(DomainEvent.forTenant("calendar.booking.created", result.appointmentId(),
                request.tenantId(), Map.of("provider", providerName(request.tenantId()), "serviceType", safe(request.serviceType()))));
        return result;
    }

    public AppointmentResult cancel(String tenantId, String appointmentId) {
        AppointmentResult result = "tenant-routed".equalsIgnoreCase(mode)
                ? client(tenantId).cancel(connection(tenantId), appointmentId)
                : new AppointmentResult(true, appointmentId, null, "Appointment cancelled.");
        if (result.successful()) events.publish(DomainEvent.forTenant("calendar.booking.cancelled", appointmentId,
                tenantId, Map.of("provider", providerName(tenantId))));
        return result;
    }

    public String providerName(String tenantId) {
        if (!"tenant-routed".equalsIgnoreCase(mode)) return "mock";
        return connection(tenantId).getProvider().name();
    }

    private CalendarConnection connection(String tenantId) {
        return repository.findByTenantIdAndEnabledTrue(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("No enabled calendar connection for tenant: " + tenantId));
    }

    private CalendarClient client(String tenantId) {
        return switch (connection(tenantId).getProvider()) {
            case GOOGLE_CALENDAR -> google;
            case CALENDLY -> calendly;
            case CAL_COM -> calCom;
        };
    }

    private List<AppointmentSlot> mockSlots(String tenantId, String serviceType, Instant from, Instant to) {
        java.util.ArrayList<AppointmentSlot> slots = new java.util.ArrayList<>();
        Instant cursor = from;
        while (cursor.plus(Duration.ofHours(1)).compareTo(to) <= 0 && slots.size() < 8) {
            slots.add(new AppointmentSlot("mock_" + tenantId + "_" + cursor.getEpochSecond(), cursor,
                    cursor.plus(Duration.ofHours(1)), safe(serviceType)));
            cursor = cursor.plus(Duration.ofHours(1));
        }
        return List.copyOf(slots);
    }

    private String safe(String value) { return value == null || value.isBlank() ? "general" : value; }
}
