package com.holos.controller;

import com.holos.config.LiveKitProperties;
import com.holos.domain.CallSession;
import com.holos.observability.OperationalMetrics;
import com.holos.realtime.LiveKitMediaBridgeClient;
import com.holos.service.BankingVoiceAgentService;
import com.holos.voice.VoiceProvider;
import io.livekit.server.WebhookReceiver;
import java.util.Map;
import livekit.LivekitModels;
import livekit.LivekitWebhook;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Learns about a LiveKit-native SIP call the way {@link VoiceCallController}'s Twilio/Exotel
 * endpoints learn about theirs — a provider webhook, one {@link BankingVoiceAgentService#startSession}
 * call, done. Deliberately its own controller rather than a method on {@code VoiceCallController}:
 * LiveKit's webhook auth (a signed JWT over the exact raw body, verified by
 * {@link WebhookReceiver}) is a genuinely different shape from Twilio's form-signature or Exotel's
 * shared-secret header, and {@code @ConditionalOnProperty} only works cleanly at the bean/class
 * level, not per-method.
 *
 * <p>Listens for {@code participant_joined} specifically, not {@code room_started}: a SIP dispatch
 * rule can start a room before the caller's own participant (and therefore their phone number, in
 * {@link LivekitModels.ParticipantInfo#getIdentity()}) exists, so {@code room_started} alone would
 * mean starting a session with no caller identity — the same information Twilio's inbound webhook
 * always has by the time it fires. {@link LivekitModels.ParticipantInfo.Kind#SIP} filters out
 * non-SIP participants (an ordinary browser/WebRTC participant joining the same room later would
 * also fire {@code participant_joined}) so this never starts a second session for the same call.
 *
 * <p>The Java-side wiring closes the loop with {@link LiveKitMediaBridgeClient}: once the
 * {@code CallSession} exists, {@code joinRoom} tells the media runtime to become the room
 * participant and start bridging the caller's audio through the existing mock STT/turn-detection
 * loop, calling back into this app's own {@code POST /api/v1/ai/sessions/{sessionId}/turns} for
 * each finished turn — see {@code proto/media.proto}'s {@code JoinLiveKitRoom} javadoc for the full
 * reasoning. On {@code participant_left}/{@code room_finished} the session and the room participant
 * are torn down the same way: {@code endSession} closes out billing/QA/post-call analysis exactly
 * as {@code BankMediaStreamHandler.afterConnectionClosed} already does for a Twilio/Exotel call,
 * and {@code leaveRoom} releases the media runtime's room participant.
 */
@RestController
@RequestMapping("/voice/livekit")
@ConditionalOnProperty(prefix = "agent.livekit", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(LiveKitProperties.class)
public class LiveKitWebhookController {

    private static final String PARTICIPANT_JOINED = "participant_joined";
    private static final String PARTICIPANT_LEFT = "participant_left";
    private static final String ROOM_FINISHED = "room_finished";

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final OperationalMetrics operationalMetrics;
    private final WebhookReceiver webhookReceiver;
    private final LiveKitMediaBridgeClient mediaBridgeClient;

    public LiveKitWebhookController(
            BankingVoiceAgentService bankingVoiceAgentService,
            OperationalMetrics operationalMetrics,
            LiveKitProperties properties,
            LiveKitMediaBridgeClient mediaBridgeClient
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.operationalMetrics = operationalMetrics;
        this.webhookReceiver = new WebhookReceiver(properties.getApiKey(), properties.getApiSecret());
        this.mediaBridgeClient = mediaBridgeClient;
    }

    @PostMapping("/webhook")
    public Map<String, Object> webhook(
            @RequestBody String rawBody,
            @RequestHeader(name = "Authorization", required = false) String authHeader
    ) {
        LivekitWebhook.WebhookEvent event = verify(rawBody, authHeader);
        String roomName = event.getRoom().getName();

        boolean isSipParticipant = event.getParticipant().getKind() == LivekitModels.ParticipantInfo.Kind.SIP;
        boolean isSipCallStart = PARTICIPANT_JOINED.equals(event.getEvent()) && isSipParticipant;
        boolean isCallEnd = ROOM_FINISHED.equals(event.getEvent())
                || (PARTICIPANT_LEFT.equals(event.getEvent()) && isSipParticipant);

        if (isSipCallStart) {
            bankingVoiceAgentService.startSession(
                    roomName,
                    event.getParticipant().getIdentity(),
                    "",
                    VoiceProvider.LIVEKIT.name()
            );
            mediaBridgeClient.joinRoom(roomName, CallSession.DEFAULT_TENANT_ID);
        } else if (isCallEnd) {
            bankingVoiceAgentService.endSession(roomName);
            mediaBridgeClient.leaveRoom(roomName);
        }

        return Map.of(
                "status", "accepted",
                "provider", VoiceProvider.LIVEKIT.name(),
                "event", event.getEvent(),
                "sessionStarted", isSipCallStart,
                "sessionEnded", isCallEnd
        );
    }

    private LivekitWebhook.WebhookEvent verify(String rawBody, String authHeader) {
        try {
            return webhookReceiver.receive(rawBody, authHeader);
        } catch (RuntimeException exception) {
            operationalMetrics.recordWebhookSignatureFailure(VoiceProvider.LIVEKIT.name());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid LiveKit webhook signature", exception);
        }
    }
}
