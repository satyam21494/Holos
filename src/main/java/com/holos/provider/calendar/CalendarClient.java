package com.holos.provider.calendar;

import com.holos.integration.AppointmentRequest;
import com.holos.integration.AppointmentResult;
import com.holos.integration.AppointmentSlot;
import java.time.Instant;
import java.util.List;

public interface CalendarClient {
    CalendarProvider provider();
    List<AppointmentSlot> findAvailableSlots(CalendarConnection connection, String serviceType,
                                             Instant from, Instant to);
    AppointmentResult book(CalendarConnection connection, AppointmentRequest request);
    AppointmentResult cancel(CalendarConnection connection, String appointmentId);
}
