package com.holos.provider.calendar;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class GoogleCalendarClient extends HttpCalendarClientSupport {
    private static final String BASE_URL = "https://www.googleapis.com";

    @Autowired
    public GoogleCalendarClient(ObjectMapper mapper) { this(mapper, null); }

    GoogleCalendarClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }

    @Override public CalendarProvider provider() { return CalendarProvider.GOOGLE_CALENDAR; }

    @Override
    public List<AppointmentSlot> findAvailableSlots(CalendarConnection connection, String serviceType,
                                                     Instant from, Instant to) {
        String calendarId = connection.getSecondaryCredential() == null || connection.getSecondaryCredential().isBlank()
                ? "primary" : connection.getSecondaryCredential();
        JsonBody body = new JsonBody(from.toString(), to.toString(), calendarId);
        var response = send("POST", baseUrl(connection, BASE_URL) + "/calendar/v3/freeBusy", connection,
                Map.of("timeMin", body.from, "timeMax", body.to, "items", List.of(Map.of("id", body.calendarId))),
                bearer(connection));
        return slotsFromGoogleFreeBusy(response, from, to, calendarId, serviceType);
    }

    @Override
    public AppointmentResult book(CalendarConnection connection, AppointmentRequest request) {
        String calendarId = connection.getSecondaryCredential() == null || connection.getSecondaryCredential().isBlank()
                ? "primary" : connection.getSecondaryCredential();
        Instant start = startFromSlotId(request.slotId());
        var response = send("POST", baseUrl(connection, BASE_URL) + "/calendar/v3/calendars/" + encode(calendarId) + "/events",
                connection, eventBody(request.serviceType(), request.notes(), start, start.plusSeconds(1800)), bearer(connection));
        return bookingFrom(response);
    }

    @Override
    public AppointmentResult cancel(CalendarConnection connection, String appointmentId) {
        String calendarId = connection.getSecondaryCredential() == null || connection.getSecondaryCredential().isBlank()
                ? "primary" : connection.getSecondaryCredential();
        send("DELETE", baseUrl(connection, BASE_URL) + "/calendar/v3/calendars/" + encode(calendarId) + "/events/" + encode(appointmentId),
                connection, null, bearer(connection));
        return cancelled();
    }

    private String encode(String value) { return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8); }
    private record JsonBody(String from, String to, String calendarId) { }
}
