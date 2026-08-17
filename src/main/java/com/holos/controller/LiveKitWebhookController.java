package com.holos.controller;

import com.holos.config.LiveKitProperties;
import com.holos.observability.OperationalMetrics;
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
 * <p>This is deliberately the full extent of the Java-side wiring for now: it creates a
 * {@code CallSession}, exactly as every other inbound provider does, but does not yet bridge that
 * session's audio to anything — {@code holos_media.livekit_agent}'s room participant and this
 * webhook-created session are not yet connected to each other. See
 * docs/holos-rebuild-plan.md's Stage 6 entry for why that bridge is separate, later work.
 */
@RestController
@RequestMapping("/voice/livekit")
@ConditionalOnProperty(prefix = "agent.livekit", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(LiveKitProperties.class)
public class LiveKitWebhookController {

    private static final String PARTICIPANT_JOINED = "participant_joined";

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final OperationalMetrics operationalMetrics;
    private final WebhookReceiver webhookReceiver;

    public LiveKitWebhookController(
            BankingVoiceAgentService bankingVoiceAgentService,
            OperationalMetrics operationalMetrics,
            LiveKitProperties properties
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.operationalMetrics = operationalMetrics;
        this.webhookReceiver = new WebhookReceiver(properties.getApiKey(), properties.getApiSecret());
    }

    @PostMapping("/webhook")
    public Map<String, Object> webhook(
            @RequestBody String rawBody,
            @RequestHeader(name = "Authorization", required = false) String authHeader
    ) {
        LivekitWebhook.WebhookEvent event = verify(rawBody, authHeader);

        boolean isSipCallStart = PARTICIPANT_JOINED.equals(event.getEvent())
                && event.getParticipant().getKind() == LivekitModels.ParticipantInfo.Kind.SIP;

        if (isSipCallStart) {
            bankingVoiceAgentService.startSession(
                    event.getRoom().getName(),
                    event.getParticipant().getIdentity(),
                    "",
                    VoiceProvider.LIVEKIT.name()
            );
        }

        return Map.of(
                "status", "accepted",
                "provider", VoiceProvider.LIVEKIT.name(),
                "event", event.getEvent(),
                "sessionStarted", isSipCallStart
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
