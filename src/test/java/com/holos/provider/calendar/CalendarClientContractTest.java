package com.holos.provider.calendar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.integration.AppointmentRequest;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Contract tests against a local stub: what each calendar adapter sends (path, auth, body), how it reads
 * the reply, and how it fails. They pin Holos's side of the contract; they do not prove the live
 * provider still accepts these requests.
 */
class CalendarClientContractTest {

    record Captured(String method, String path, String auth, String body) { }

    private HttpServer server;
    private final List<Captured> seen = new ArrayList<>();
    private String base;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void reply(int status, String body) {
        server.createContext("/", exchange -> {
            String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            seen.add(new Captured(exchange.getRequestMethod(), exchange.getRequestURI().getRawPath(),
                    exchange.getRequestHeaders().getFirst("Authorization"), request));
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, payload.length == 0 ? -1 : payload.length);
            if (payload.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            }
            exchange.close();
        });
        server.start();
    }

    private static CalendarConnection connection(CalendarProvider provider, String secondary) {
        return new CalendarConnection("tenant-a", provider, "tok-123", secondary, null);
    }

    private static AppointmentRequest request(String slotId) {
        return new AppointmentRequest("tenant-a", "Asha Rao", slotId, "Consultation", "first visit");
    }

    @Test
    void googleFreeBusyUsesBearerAuthAndOffersOnlyUnoccupiedHalfHours() {
        reply(200, "{\"calendars\":{\"primary\":{\"busy\":[{\"start\":\"2026-10-06T10:00:00Z\",\"end\":\"2026-10-06T10:30:00Z\"}]}}}");
        var client = new GoogleCalendarClient(new ObjectMapper(), base);

        var slots = client.findAvailableSlots(connection(CalendarProvider.GOOGLE_CALENDAR, null), "Consultation",
                Instant.parse("2026-10-06T09:30:00Z"), Instant.parse("2026-10-06T11:00:00Z"));

        assertThat(seen).hasSize(1);
        assertThat(seen.get(0).method()).isEqualTo("POST");
        assertThat(seen.get(0).path()).isEqualTo("/calendar/v3/freeBusy");
        assertThat(seen.get(0).auth()).isEqualTo("Bearer tok-123");
        assertThat(slots).extracting(s -> s.startsAt().toString())
                .containsExactly("2026-10-06T09:30:00Z", "2026-10-06T10:30:00Z");
    }

    @Test
    void googleBookingUsesTheRequestedSlotNotAGuessedTime() {
        reply(200, "{\"id\":\"evt-9\"}");
        var client = new GoogleCalendarClient(new ObjectMapper(), base);
        long epoch = Instant.parse("2026-10-07T04:30:00Z").getEpochSecond();

        var result = client.book(connection(CalendarProvider.GOOGLE_CALENDAR, "work@example.com"), request("google_" + epoch));

        assertThat(result.successful()).isTrue();
        assertThat(seen.get(0).path()).isEqualTo("/calendar/v3/calendars/work%40example.com/events");
        assertThat(seen.get(0).body()).contains("\"dateTime\":\"2026-10-07T04:30:00Z\"")
                .contains("\"dateTime\":\"2026-10-07T05:00:00Z\"");
    }

    @Test
    void aSlotIdThatIsNotATimeIsRefusedInsteadOfBookingTheWrongTime() {
        var google = new GoogleCalendarClient(new ObjectMapper(), "http://127.0.0.1:1");
        for (String bad : new String[] {null, "", "slot-7", "google_abc"}) {
            assertThatThrownBy(() -> google.book(connection(CalendarProvider.GOOGLE_CALENDAR, null), request(bad)))
                    .as(String.valueOf(bad)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void calComAndCalendlyBookTheRequestedStart() {
        reply(200, "{\"data\":{\"uid\":\"b-1\",\"start\":\"2026-10-07T04:30:00Z\"}}");
        new CalComClient(new ObjectMapper(), base).book(connection(CalendarProvider.CAL_COM, "intro-call"), request("2026-10-07T04:30:00Z"));
        assertThat(seen).hasSize(1);
        assertThat(seen.get(0).body()).contains("\"start\":\"2026-10-07T04:30:00Z\"");
    }

    @Test
    void calendlyBooksThroughInviteesWithEmailAndCancelsThroughTheCancellationEndpoint() {
        reply(201, "{\"resource\":{\"event\":\"https://api.calendly.com/scheduled_events/EV123\",\"status\":\"active\"}}");
        var client = new CalendlyClient(new ObjectMapper(), base);
        var conn = connection(CalendarProvider.CALENDLY, "https://api.calendly.com/event_types/E1");
        var booked = client.book(conn, new AppointmentRequest("tenant-a", "Asha Rao", "2026-10-07T04:30:00Z", "Consultation", null, "asha@example.com"));
        assertThat(booked.appointmentId()).isEqualTo("EV123");
        assertThat(seen.get(0).method()).isEqualTo("POST");
        assertThat(seen.get(0).path()).isEqualTo("/invitees");
        assertThat(seen.get(0).body()).contains("\"event_type\":\"https://api.calendly.com/event_types/E1\"")
                .contains("\"start_time\":\"2026-10-07T04:30:00Z\"").contains("\"email\":\"asha@example.com\"")
                .contains("\"timezone\":\"UTC\"");
        client.cancel(conn, "https://api.calendly.com/scheduled_events/EV123");
        assertThat(seen.get(1).method()).isEqualTo("POST");
        assertThat(seen.get(1).path()).isEqualTo("/scheduled_events/EV123/cancellation");
    }

    @Test
    void calendlyRefusesToBookWithoutAnInviteeEmail() {
        var client = new CalendlyClient(new ObjectMapper(), "http://127.0.0.1:1");
        assertThatThrownBy(() -> client.book(connection(CalendarProvider.CALENDLY, "x"), request("2026-10-07T04:30:00Z")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("email");
    }

    @Test
    void aSlotWithNoIdOfItsOwnIsOfferedUnderItsStartTimeSoItCanBeBooked() {
        reply(200, "{\"data\":[{\"start\":\"2026-10-07T04:30:00Z\"}]}");
        var slots = new CalComClient(new ObjectMapper(), base).findAvailableSlots(
                connection(CalendarProvider.CAL_COM, "intro-call"), "intro-call",
                Instant.parse("2026-10-07T00:00:00Z"), Instant.parse("2026-10-08T00:00:00Z"));
        assertThat(slots).hasSize(1);
        assertThat(slots.get(0).slotId()).isEqualTo("2026-10-07T04:30:00Z");
    }

    @Test
    void aProviderErrorStatusSurfacesAsAnErrorWithoutLeakingTheBody() {
        reply(401, "{\"error\":\"secret-detail-should-not-leak\"}");
        var client = new GoogleCalendarClient(new ObjectMapper(), base);
        assertThatThrownBy(() -> client.cancel(connection(CalendarProvider.GOOGLE_CALENDAR, null), "evt-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("HTTP 401")
                .hasMessageNotContaining("secret-detail");
    }

    @Test
    void cancelDeletesTheEncodedEventAndAnEmptySuccessBodyIsFine() {
        reply(204, "");
        var result = new GoogleCalendarClient(new ObjectMapper(), base)
                .cancel(connection(CalendarProvider.GOOGLE_CALENDAR, null), "evt/1");
        assertThat(seen.get(0).method()).isEqualTo("DELETE");
        assertThat(seen.get(0).path()).isEqualTo("/calendar/v3/calendars/primary/events/evt%2F1");
        assertThat(result.successful()).isTrue();
    }

    @Test
    void anOversizedProviderResponseIsRefused() {
        reply(200, "{\"x\":\"" + "a".repeat(HttpCalendarClientSupport.MAX_RESPONSE_BYTES + 10) + "\"}");
        var client = new GoogleCalendarClient(new ObjectMapper(), base);
        assertThatThrownBy(() -> client.findAvailableSlots(connection(CalendarProvider.GOOGLE_CALENDAR, null), "x",
                Instant.parse("2026-10-06T09:00:00Z"), Instant.parse("2026-10-06T10:00:00Z")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("size");
    }
}
