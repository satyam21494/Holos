package com.holos.telephony.stream;

import com.holos.voice.VoiceProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;

/** Provider-neutral callback contract used by adapters and replay tooling. */
public record RecordStreamLifecycleCallbackRequest(
        @NotNull VoiceProvider provider,
        @NotNull StreamLifecycleStatus status,
        @NotBlank String sessionId,
        @NotBlank String streamId,
        @PositiveOrZero Long durationMillis,
        String reason,
        Instant occurredAt,
        String providerEventId
) {
}
