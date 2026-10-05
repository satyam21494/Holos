package com.holos.provider.calendar;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CalendlyClient extends HttpCalendarClientSupport {
    private static final String BASE_URL = "https://api.calendly.com";

    @Autowired
    public CalendlyClient(ObjectMapper mapper) { this(mapper, null); }
    CalendlyClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public CalendarProvider provider() { return CalendarProvider.CALENDLY; }

    @Override
    public List<AppointmentSlot> findAvailableSlots(CalendarConnection connection, String serviceType,
                                                     Instant from, Instant to) {
        String eventType = connection.getSecondaryCredential();
        String endpoint = baseUrl(connection, BASE_URL) + "/event_type_available_times?event_type="
                + encode(eventType) + "&start_time=" + encode(from.toString()) + "&end_time=" + encode(to.toString());
        return slotsFrom(send("GET", endpoint, connection, null, bearer(connection)), from, to, serviceType);
    }

    @Override
    public AppointmentResult book(CalendarConnection connection, AppointmentRequest request) {
        // Calendly books through POST /invitees (not /scheduled_events), and it emails the invitee, so an
        // email is required. The API also requires an IANA timezone; Holos does not carry the caller's, so
        // UTC is sent (the invite itself shows the right instant). Per Calendly's public developer docs;
        // not yet exercised against a live account (paid Calendly plan, scheduled_events:write scope).
        if (request.customerEmail() == null || request.customerEmail().isBlank()) {
            throw new IllegalArgumentException("Calendly needs the invitee's email address to book.");
        }
        Instant start = startFromSlotId(request.slotId());
        Map<String, Object> invitee = new LinkedHashMap<>();
        invitee.put("name", request.customerReference());
        invitee.put("email", request.customerEmail());
        invitee.put("timezone", "UTC");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("event_type", connection.getSecondaryCredential());
        body.put("start_time", start.toString());
        body.put("invitee", invitee);
        if (request.notes() != null && !request.notes().isBlank()) {
            body.put("questions_and_answers", List.of());
        }
        var response = send("POST", baseUrl(connection, BASE_URL) + "/invitees", connection, body, bearer(connection));
        var resource = response.has("resource") ? response.path("resource") : response;
        String event = firstText(resource, "event", "uri");
        String id = event == null ? "calendly_booking" : event.substring(event.lastIndexOf('/') + 1);
        return AppointmentResult.booked(id, start);
    }

    @Override
    public AppointmentResult cancel(CalendarConnection connection, String appointmentId) {
        String uuid = appointmentId.substring(appointmentId.lastIndexOf('/') + 1);
        send("POST", baseUrl(connection, BASE_URL) + "/scheduled_events/" + encode(uuid) + "/cancellation", connection,
                Map.of("reason", "Cancelled by Holos"), bearer(connection));
        return cancelled();
    }

    private String encode(String value) { return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8); }
}
