package com.holos.provider.calendar;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

abstract class HttpCalendarClientSupport implements CalendarClient {

    static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    protected final ObjectMapper mapper;
    protected final HttpClient httpClient;
    private final String baseUrlOverride;

    protected HttpCalendarClientSupport(ObjectMapper mapper, String baseUrlOverride) {
        this.mapper = mapper;
        this.baseUrlOverride = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    protected String baseUrl(CalendarConnection connection, String fallback) {
        String configured = baseUrlOverride != null ? baseUrlOverride : connection.getApiDomain();
        return trimTrailing(configured == null || configured.isBlank() ? fallback : configured);
    }

    protected JsonNode send(String method, String endpoint, CalendarConnection connection,
                            Object body, Map<String, String> headers) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20));
            headers.forEach(builder::header);
            if (body == null) {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                builder.method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                        .header("Content-Type", "application/json");
            }
            HttpResponse<java.io.InputStream> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
            try (java.io.InputStream stream = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException("Calendar provider request failed with HTTP " + response.statusCode());
                }
                // Bounded read: a misbehaving or compromised provider endpoint cannot make this buffer unbounded data.
                byte[] bytes = stream.readNBytes(MAX_RESPONSE_BYTES + 1);
                if (bytes.length > MAX_RESPONSE_BYTES) {
                    throw new IllegalStateException("Calendar provider response exceeded the allowed size");
                }
                String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
                return text.isBlank() ? mapper.createObjectNode() : mapper.readTree(text);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to call calendar provider", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Calendar provider request interrupted", exception);
        }
    }

    protected Map<String, String> bearer(CalendarConnection connection) {
        return Map.of("Authorization", "Bearer " + connection.getAccessToken(), "Accept", "application/json");
    }

    protected List<AppointmentSlot> slotsFrom(JsonNode root, Instant from, Instant to, String resourceName) {
        List<AppointmentSlot> slots = new ArrayList<>();
        JsonNode values = root.path("slots");
        if (!values.isArray()) values = root.path("data");
        if (!values.isArray()) values = root.path("collection");
        if (values.isArray()) {
            for (JsonNode value : values) {
                String start = firstText(value, "start", "start_time", "startTime", "date");
                String end = firstText(value, "end", "end_time", "endTime");
                Instant startsAt = parseInstant(start);
                Instant endsAt = parseInstant(end);
                if (startsAt != null && endsAt == null) endsAt = startsAt.plus(Duration.ofMinutes(30));
                if (startsAt != null && endsAt != null && !startsAt.isBefore(from) && startsAt.isBefore(to)) {
                    String slotId = firstText(value, "id", "slot_id", "slotId", "uri");
                    slots.add(new AppointmentSlot(slotId != null ? slotId : startsAt.toString(),
                            startsAt, endsAt, firstText(value, "resourceName", "resource", "name", "event_type")));
                }
            }
        }
        return List.copyOf(slots);
    }

    protected List<AppointmentSlot> slotsFromGoogleFreeBusy(JsonNode root, Instant from, Instant to,
                                                              String calendarId, String serviceType) {
        List<AppointmentSlot> result = new ArrayList<>();
        JsonNode busy = root.path("calendars").path(calendarId).path("busy");
        Instant cursor = from;
        while (cursor.plus(Duration.ofMinutes(30)).compareTo(to) <= 0) {
            Instant end = cursor.plus(Duration.ofMinutes(30));
            boolean occupied = false;
            if (busy.isArray()) {
                for (JsonNode interval : busy) {
                    Instant busyStart = parseInstant(interval.path("start").asText(null));
                    Instant busyEnd = parseInstant(interval.path("end").asText(null));
                    if (busyStart != null && busyEnd != null && cursor.isBefore(busyEnd) && end.isAfter(busyStart)) {
                        occupied = true;
                        break;
                    }
                }
            }
            if (!occupied) result.add(new AppointmentSlot(
                    "google_" + cursor.getEpochSecond(), cursor, end,
                    serviceType == null || serviceType.isBlank() ? "Google Calendar" : serviceType));
            cursor = end;
        }
        return List.copyOf(result);
    }

    protected AppointmentResult bookingFrom(JsonNode root) {
        String id = firstText(root, "id", "uid", "uri");
        JsonNode data = root.path("data");
        if (id == null && data.isObject()) id = firstText(data, "id", "uid", "uri");
        Instant startsAt = parseInstant(firstText(root, "start", "start_time", "startTime"));
        if (startsAt == null && data.isObject()) startsAt = parseInstant(firstText(data, "start", "start_time", "startTime"));
        return AppointmentResult.booked(id == null ? "calendar_booking" : id, startsAt);
    }

    protected AppointmentResult cancelled() {
        return new AppointmentResult(true, null, null, "Appointment cancelled.");
    }

    protected String firstText(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode candidate = node.path(name);
            if (candidate.isTextual() && !candidate.asText().isBlank()) return candidate.asText();
        }
        return null;
    }

    protected Instant parseInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Instant.parse(value); } catch (Exception ignored) { return null; }
    }

    /**
     * The start time a slot id stands for. Slot ids this package issues are either a Google free/busy
     * id ({@code google_<epoch seconds>}) or the slot's own ISO-8601 start. Anything else cannot be
     * turned into a time, and booking a guessed time is worse than refusing, so it is an error.
     */
    protected Instant startFromSlotId(String slotId) {
        if (slotId != null && slotId.startsWith("google_")) {
            try {
                return Instant.ofEpochSecond(Long.parseLong(slotId.substring("google_".length())));
            } catch (NumberFormatException ignored) {
                // falls through to the error below
            }
        }
        Instant parsed = parseInstant(slotId);
        if (parsed == null) {
            throw new IllegalArgumentException("Slot id does not identify a bookable start time: " + slotId);
        }
        return parsed;
    }

    protected Map<String, Object> eventBody(String serviceType, String notes, Instant startsAt, Instant endsAt) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("summary", serviceType == null || serviceType.isBlank() ? "Holos appointment" : serviceType);
        body.put("description", notes == null ? "Booked by Holos" : notes);
        body.put("start", Map.of("dateTime", startsAt.toString()));
        body.put("end", Map.of("dateTime", endsAt.toString()));
        return body;
    }

    protected String trimTrailing(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
