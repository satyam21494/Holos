package com.bankvoiceagent.voice;

import com.bankvoiceagent.domain.AgentTurn;
import java.util.LinkedHashMap;
import java.util.Map;

public final class VoiceStreamResponse {

    private VoiceStreamResponse() {
    }

    public static Map<String, Object> sessionStarted(String sessionId, VoiceProvider provider) {
        return Map.of(
                "event", "session.started",
                "sessionId", sessionId,
                "provider", provider.name()
        );
    }

    public static Map<String, Object> streamStarted(String sessionId, String streamId, VoiceProvider provider) {
        return Map.of(
                "event", "stream.started",
                "sessionId", sessionId,
                "streamId", streamId,
                "provider", provider.name()
        );
    }

    public static Map<String, Object> mediaFrameAccepted(String sessionId, String streamId, VoiceProvider provider) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("event", "media.accepted");
        response.put("sessionId", sessionId);
        response.put("streamId", streamId == null ? "" : streamId);
        response.put("provider", provider.name());
        response.put("next", "Audio frame accepted. Attach streaming STT/OpenAI Realtime audio forwarding here.");
        return response;
    }

    public static Map<String, Object> agentTurn(String sessionId, AgentTurn turn) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("event", "agent");
        response.put("sessionId", sessionId);
        response.put("text", turn.text());
        response.put("intent", turn.intent().name());
        response.put("escalationRequired", turn.escalationRequired());
        response.put("escalationReason", turn.escalationReason() == null ? "" : turn.escalationReason().name());
        response.put("toolName", turn.toolName() == null ? "" : turn.toolName());
        response.put("toolReference", turn.toolReference() == null ? "" : turn.toolReference());
        response.put("memorySummary", turn.memorySummary() == null ? "" : turn.memorySummary());
        return response;
    }
}
