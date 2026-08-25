package com.holos.telephony.stream;

import com.holos.voice.VoiceProvider;
import java.time.Instant;

public record TelephonyStreamLifecycleResponse(
        String lifecycleId,
        String tenantId,
        String sessionId,
        VoiceProvider provider,
        String streamId,
        StreamLifecycleStatus status,
        Instant startedAt,
        Instant endedAt,
        Long durationMillis,
        String reason,
        String providerEventId,
        Instant lastEventAt,
        int callbackCount
) {

    public static TelephonyStreamLifecycleResponse from(TelephonyStreamLifecycle lifecycle) {
        return new TelephonyStreamLifecycleResponse(
                lifecycle.getLifecycleId(), lifecycle.getTenantId(), lifecycle.getSessionId(),
                lifecycle.getProvider(), lifecycle.getStreamId(), lifecycle.getStatus(),
                lifecycle.getStartedAt(), lifecycle.getEndedAt(), lifecycle.getDurationMillis(),
                lifecycle.getReason(), lifecycle.getProviderEventId(), lifecycle.getLastEventAt(),
                lifecycle.getCallbackCount()
        );
    }
}
