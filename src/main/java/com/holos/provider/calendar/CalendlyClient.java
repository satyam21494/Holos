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
        Map<String, Object> invitee = new LinkedHashMap<>();
        invitee.put("name", request.customerReference());
        invitee.put("notes", request.notes() == null ? "" : request.notes());
        var response = send("POST", baseUrl(connection, BASE_URL) + "/scheduled_events", connection,
                Map.of("event_type", connection.getSecondaryCredential(), "start_time", startFromSlotId(request.slotId()).toString(),
                        "invitee", invitee), bearer(connection));
        return bookingFrom(response);
    }

    @Override
    public AppointmentResult cancel(CalendarConnection connection, String appointmentId) {
        send("DELETE", baseUrl(connection, BASE_URL) + "/scheduled_events/" + encode(appointmentId), connection, null, bearer(connection));
        return cancelled();
    }

    private String encode(String value) { return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8); }
}
