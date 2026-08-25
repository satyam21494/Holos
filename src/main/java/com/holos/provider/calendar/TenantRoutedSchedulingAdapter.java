package com.holos.provider.calendar;

import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import com.holos.integration.SchedulingPort;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.integration.scheduling.provider", havingValue = "tenant-routed")
public class TenantRoutedSchedulingAdapter implements SchedulingPort {
    private final CalendarRouter router;
    public TenantRoutedSchedulingAdapter(CalendarRouter router) { this.router = router; }
    @Override public List<AppointmentSlot> findAvailableSlots(String tenantId, String serviceType, Instant from, Instant to) {
        return router.findAvailableSlots(tenantId, serviceType, from, to);
    }
    @Override public AppointmentResult book(AppointmentRequest request) { return router.book(request); }
    @Override public AppointmentResult cancel(String tenantId, String appointmentId) { return router.cancel(tenantId, appointmentId); }
    @Override public String providerName() { return "tenant-routed-calendar"; }
}
