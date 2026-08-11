package com.bankvoiceagent.realtime;

import com.bankvoiceagent.domain.CallSession;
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
}
