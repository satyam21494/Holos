package com.holos.provider.calendar;

import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
@RequestMapping("/api/v1/tenants/{tenantId}/calendar")
public class CalendarController {
    private final CalendarConnectionService connections;
    private final CalendarRouter router;
    public CalendarController(CalendarConnectionService connections, CalendarRouter router) {
        this.connections = connections; this.router = router;
    }
    @PutMapping("/connection")
    public CalendarConnectionResponse connect(
            @PathVariable String tenantId, @RequestBody ConnectCalendarRequest request, Authentication authentication
    ) {
        if (request.provider() == null || request.accessToken() == null || request.accessToken().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "provider and accessToken are required");
        return CalendarConnectionResponse.from(connections.connect(tenantId, request.provider(), request.accessToken(),
                request.secondaryCredential(), request.apiDomain(), authentication, request.rotatedBy()));
    }
    @GetMapping("/connection")
    public CalendarConnectionResponse connection(@PathVariable String tenantId) {
        return connections.find(tenantId).map(CalendarConnectionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No calendar connection for tenant: " + tenantId));
    }
    @DeleteMapping("/connection")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@PathVariable String tenantId) {
        try { connections.disconnect(tenantId); }
        catch (EntityNotFoundException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage()); }
    }
    @GetMapping("/availability")
    public List<AppointmentSlot> availability(@PathVariable String tenantId, @RequestParam String serviceType,
                                               @RequestParam Instant from, @RequestParam Instant to) {
        if (!from.isBefore(to)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be before to");
        return router.findAvailableSlots(tenantId, serviceType, from, to);
    }
    @PostMapping("/bookings")
    public AppointmentResult book(@PathVariable String tenantId, @RequestBody CalendarBookingRequest request) {
        return router.book(new AppointmentRequest(tenantId, request.customerReference(), request.slotId(),
                request.serviceType(), request.notes(), request.customerEmail()));
    }
    @DeleteMapping("/bookings/{appointmentId}")
    public AppointmentResult cancel(@PathVariable String tenantId, @PathVariable String appointmentId) {
        return router.cancel(tenantId, appointmentId);
    }
}
