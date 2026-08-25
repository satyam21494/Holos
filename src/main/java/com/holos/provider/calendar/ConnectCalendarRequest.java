package com.holos.provider.calendar;

public record ConnectCalendarRequest(
        CalendarProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain
) {
}
