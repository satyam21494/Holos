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
public class CalComClient extends HttpCalendarClientSupport {
    private static final String BASE_URL = "https://api.cal.com/v2";

    @Autowired
    public CalComClient(ObjectMapper mapper) { this(mapper, null); }
    CalComClient(ObjectMapper mapper, String baseUrlOverride) { super(mapper, baseUrlOverride); }
    @Override public CalendarProvider provider() { return CalendarProvider.CAL_COM; }

    @Override
    public List<AppointmentSlot> findAvailableSlots(CalendarConnection connection, String serviceType,
                                                     Instant from, Instant to) {
        String eventType = connection.getSecondaryCredential();
        String endpoint = baseUrl(connection, BASE_URL) + "/slots?eventTypeSlug=" + encode(eventType)
                + "&start=" + encode(from.toString()) + "&end=" + encode(to.toString());
        return slotsFrom(send("GET", endpoint, connection, null, bearer(connection)), from, to, serviceType);
    }

    @Override
    public AppointmentResult book(CalendarConnection connection, AppointmentRequest request) {
        var response = send("POST", baseUrl(connection, BASE_URL) + "/bookings", connection,
                Map.of("eventTypeSlug", connection.getSecondaryCredential(), "start", startFromSlotId(request.slotId()).toString(),
                        "attendee", Map.of("name", request.customerReference(), "timeZone", "UTC"),
                        "metadata", Map.of("holosTenantId", request.tenantId())), bearer(connection));
        return bookingFrom(response);
    }

    @Override
    public AppointmentResult cancel(CalendarConnection connection, String appointmentId) {
        send("DELETE", baseUrl(connection, BASE_URL) + "/bookings/" + encode(appointmentId), connection, null, bearer(connection));
        return cancelled();
    }

    private String encode(String value) { return java.net.URLEncoder.encode(value == null ? "" : value, java.nio.charset.StandardCharsets.UTF_8); }
}
