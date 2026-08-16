package com.holos.realtime;

import com.holos.domain.CallSession;
import java.util.function.Consumer;

public interface RealtimeSessionClient {

    void startSession(CallSession session, String systemInstructions);

    void sendAgentText(CallSession session, String text);

    void endSession(CallSession session);

    default void sendAudio(String sessionId, String base64Audio) {
    }

    default void bindOutput(String sessionId, Consumer<RealtimeOutputEvent> outputSink) {
    }

    default void unbindOutput(String sessionId) {
    }

    /**
     * Releases any long-lived resource this provider owns (a connection pool, a gRPC channel) —
     * not a per-session teardown, which is {@link #endSession}. Most providers own nothing beyond
     * per-session state and take the default no-op; a provider that does own something should
     * override this and also call it from a {@code @PreDestroy} method so it runs on normal
     * application shutdown, not only when a caller remembers to.
     */
    default void close() {
    }
}
