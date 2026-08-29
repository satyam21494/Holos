package com.holos.provider.calendar;

public record ConnectCalendarRequest(
        CalendarProvider provider,
        String accessToken,
        String secondaryCredential,
        String apiDomain,
        // C4: only used as the rotation-audit actor when no real authenticated principal is
        // present. Optional; a real deployment never needs to set this.
        String rotatedBy
) {
}
