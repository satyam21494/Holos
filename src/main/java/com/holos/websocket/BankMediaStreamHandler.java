package com.holos.websocket;

import com.holos.agent.ConversationFlowRunner;
import com.holos.agent.FlowExecutionResult;
import com.holos.domain.AgentTurn;
import com.holos.realtime.RealtimeSessionClient;
import com.holos.service.BankingVoiceAgentService;
import com.holos.service.TranscriptRedactor;
import com.holos.voice.VoiceProvider;
import com.holos.voice.VoiceStreamResponse;
import com.holos.domain.CallSession;
import com.holos.conversation.TurnCoordinator;
import com.holos.tenant.TenantOnboardingService;
import com.holos.telephony.stream.StreamLifecycleStatus;
import com.holos.telephony.stream.TelephonyStreamLifecycleService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class BankMediaStreamHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(BankMediaStreamHandler.class);

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final RealtimeSessionClient realtimeSessionClient;
    private final ObjectMapper objectMapper;
    private final TenantOnboardingService tenantOnboardingService;
    private final TurnCoordinator turnCoordinator;
    private final ConversationFlowRunner conversationFlowRunner;
    private final TranscriptRedactor transcriptRedactor;
    private final TelephonyStreamLifecycleService streamLifecycleService;

    public BankMediaStreamHandler(
            BankingVoiceAgentService bankingVoiceAgentService,
            RealtimeSessionClient realtimeSessionClient,
            ObjectMapper objectMapper,
            TenantOnboardingService tenantOnboardingService,
            TurnCoordinator turnCoordinator,
            ConversationFlowRunner conversationFlowRunner,
            TranscriptRedactor transcriptRedactor,
            TelephonyStreamLifecycleService streamLifecycleService
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.realtimeSessionClient = realtimeSessionClient;
        this.objectMapper = objectMapper;
        this.tenantOnboardingService = tenantOnboardingService;
        this.turnCoordinator = turnCoordinator;
        this.conversationFlowRunner = conversationFlowRunner;
        this.transcriptRedactor = transcriptRedactor;
        this.streamLifecycleService = streamLifecycleService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String sessionId = queryParam(session, "sessionId", session.getId());
        String caller = queryParam(session, "caller", "unknown");
        String deviceId = queryParam(session, "deviceId", "");
        String tenantId = queryParam(session, "tenantId", CallSession.DEFAULT_TENANT_ID);
        VoiceProvider provider = provider(queryParam(session, "provider", VoiceProvider.BROWSER.name()));
        session.getAttributes().put("bankSessionId", sessionId);
        session.getAttributes().put("caller", caller);
        session.getAttributes().put("deviceId", deviceId);
        session.getAttributes().put("tenantId", tenantId);
        session.getAttributes().put("voiceProvider", provider);
        if (provider == VoiceProvider.BROWSER) {
            startSessionIfNeeded(session, sessionId, caller, deviceId, provider, tenantId, null);
            streamLifecycleService.started(
                    tenantId, sessionId, provider, session.getId(), Instant.now(), "ws-start:" + session.getId());
            session.getAttributes().put("streamSid", session.getId());
            sendJson(session, VoiceStreamResponse.sessionStarted(sessionId, provider));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        JsonNode json = readJson(message.getPayload());
        String event = json.path("event").asText("utterance");

        if ("stop".equals(event)) {
            String sessionId = String.valueOf(session.getAttributes().getOrDefault("bankSessionId", session.getId()));
            VoiceProvider provider = (VoiceProvider) session.getAttributes()
                    .getOrDefault("voiceProvider", VoiceProvider.BROWSER);
            String streamId = streamId(session);
            String reason = json.path("reason").asText("client requested stop");
            stopStream(session, sessionId, provider, streamId, reason, "ws-stop:" + streamId);
            session.close(CloseStatus.NORMAL);
            return;
        }

        String sessionId = String.valueOf(session.getAttributes().getOrDefault("bankSessionId", session.getId()));
        VoiceProvider provider = (VoiceProvider) session.getAttributes()
                .getOrDefault("voiceProvider", VoiceProvider.BROWSER);
        if ("start".equals(event)) {
            String streamSid = json.path("start").path("streamSid").asText(UUID.randomUUID().toString());
            session.getAttributes().put("streamSid", streamSid);
            JsonNode customParameters = json.path("start").path("customParameters");
            String caller = String.valueOf(session.getAttributes().getOrDefault("caller", "unknown"));
            String deviceId = String.valueOf(session.getAttributes().getOrDefault("deviceId", ""));
            String tenantId = String.valueOf(session.getAttributes().getOrDefault("tenantId", CallSession.DEFAULT_TENANT_ID));
            if (customParameters.hasNonNull("provider")) {
                provider = provider(customParameters.path("provider").asText(provider.name()));
                session.getAttributes().put("voiceProvider", provider);
            }
            if (customParameters.hasNonNull("sessionId")) {
                sessionId = customParameters.path("sessionId").asText(sessionId);
                session.getAttributes().put("bankSessionId", sessionId);
            } else if (json.path("start").hasNonNull("callSid")) {
                sessionId = json.path("start").path("callSid").asText(sessionId);
                session.getAttributes().put("bankSessionId", sessionId);
            }
            if (customParameters.hasNonNull("caller")) {
                caller = customParameters.path("caller").asText(caller);
                session.getAttributes().put("caller", caller);
            }
            if (customParameters.hasNonNull("deviceId")) {
                deviceId = customParameters.path("deviceId").asText(deviceId);
                session.getAttributes().put("deviceId", deviceId);
            }
            if (customParameters.hasNonNull("tenantId")) {
                tenantId = customParameters.path("tenantId").asText(tenantId);
                session.getAttributes().put("tenantId", tenantId);
            }
            String agentId = customParameters.hasNonNull("agentId") ? customParameters.path("agentId").asText() : null;
            if (agentId != null) {
                session.getAttributes().put("agentId", agentId);
            }
            startSessionIfNeeded(session, sessionId, caller, deviceId, provider, tenantId, agentId);
            streamLifecycleService.started(
                    tenantId, sessionId, provider, streamSid, Instant.now(), "provider-start:" + streamSid);
            if (provider == VoiceProvider.BROWSER) {
                sendJson(session, VoiceStreamResponse.streamStarted(sessionId, streamSid, provider));
            } else {
                log.info("Voice media stream started session={} provider={} streamSid={}",
                        sessionId, provider, streamSid);
                sendStreamGreetingIfNeeded(session, sessionId);
            }
            return;
        }

        if ("media".equals(event) || json.has("media")) {
            String streamSid = String.valueOf(session.getAttributes().getOrDefault("streamSid", ""));
            String payload = json.path("media").path("payload").asText("");
            if (!payload.isBlank()) {
                if (provider == VoiceProvider.TWILIO && session.getAttributes().putIfAbsent("firstInboundAudioLogged", true) == null) {
                    log.info("Received first Twilio audio frame session={} streamSid={} payloadBytesBase64={}",
                            sessionId, streamSid, payload.length());
                }
                realtimeSessionClient.sendAudio(sessionId, payload);
            }
            if (provider == VoiceProvider.BROWSER && payload.isBlank()) {
                sendJson(session, VoiceStreamResponse.mediaFrameAccepted(sessionId, streamSid, provider));
            }
            return;
        }

        if ("secure.otp".equals(event)) {
            String otpCode = json.path("otpCode").asText("");
            if (!otpCode.matches("\\d{6}")) {
                sendJson(session, Map.of(
                        "event", "ignored",
                        "sessionId", sessionId,
                        "reason", "Enter exactly six OTP digits using the secure field."
                ));
                return;
            }
            AgentTurn turn = bankingVoiceAgentService.handleSecureOtp(
                    sessionId,
                    otpCode
            );
            if (provider == VoiceProvider.BROWSER) {
                sendJson(session, VoiceStreamResponse.agentTurn(sessionId, turn));
            }
            return;
        }

        if ("voice.biometric".equals(event)) {
            String assertionToken = json.path("assertionToken").asText("");
            if (assertionToken.isBlank()) {
                sendJson(session, Map.of(
                        "event", "ignored",
                        "sessionId", sessionId,
                        "reason", "A voice biometric assertion is required."
                ));
                return;
            }
            AgentTurn turn = bankingVoiceAgentService.handleVoiceBiometricAssertion(
                    sessionId,
                    assertionToken
            );
            if (provider == VoiceProvider.BROWSER) {
                sendJson(session, VoiceStreamResponse.agentTurn(sessionId, turn));
            }
            return;
        }

        if ("speech.started".equals(event) || "speech.activity".equals(event)) {
            long speechMillis = json.path("durationMillis").asLong(400);
            String speechSessionId = sessionId;
            turnCoordinator.onCustomerSpeech(speechSessionId, speechMillis)
                    .ifPresent(interrupted -> log.debug(
                            "Customer barge-in cancelled agent turn {} session={}",
                            interrupted.turnNumber(), speechSessionId));
            return;
        }

        if ("speech.stopped".equals(event)) {
            turnCoordinator.onCustomerSilence(sessionId);
            return;
        }

        if ("dtmf".equals(event)) {
            handleDtmf(session, sessionId, provider, json.path("dtmf").path("digit").asText(""));
            return;
        }

        if ("flow.utterance".equals(event)) {
            handleFlowUtterance(session, sessionId, provider, json);
            return;
        }

        String text = json.path("text").asText("");
        if (text.isBlank()) {
            text = json.path("transcript").asText("");
        }
        if (text.isBlank()) {
            sendJson(session, Map.of(
                    "event", "ignored",
                    "sessionId", sessionId,
                    "reason", "No transcript text found. Send an utterance or transcript event with text."
            ));
            return;
        }
        runOrchestration(session, sessionId, provider, text);
    }

    /**
     * Runs a finished customer utterance through orchestration, regardless of where the text came
     * from — typed directly over the WebSocket (the browser demo) or a finalised transcript
     * reported by a realtime provider (see {@code "input_transcript"} in {@link #sendRealtimeEvent}).
     *
     * <p>That second path is new with the media-runtime provider and is worth being explicit about:
     * it is the first realtime provider where a real telephony call actually reaches this
     * platform's own {@code WorkflowExecutor} and tool-authorization gate. OpenAI Realtime is
     * speech-to-speech — the model decides the response itself, and nothing here ever calls
     * {@code handleCustomerUtterance} for it — so this method has effectively been browser-demo-only
     * in practice until now, even though it was never written to assume that.
     */
    private void runOrchestration(WebSocketSession session, String sessionId, VoiceProvider provider, String text) {
        AgentTurn turn = bankingVoiceAgentService.handleCustomerUtterance(sessionId, text);
        // The agent now holds the floor; this also clears any prior barge-in suppression.
        turnCoordinator.beginAgentTurn(sessionId);
        if (provider == VoiceProvider.BROWSER) {
            sendJson(session, VoiceStreamResponse.agentTurn(sessionId, turn));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String sessionId = String.valueOf(session.getAttributes().getOrDefault("bankSessionId", session.getId()));
        String tenantId = String.valueOf(session.getAttributes().getOrDefault("tenantId", CallSession.DEFAULT_TENANT_ID));
        VoiceProvider provider = (VoiceProvider) session.getAttributes()
                .getOrDefault("voiceProvider", VoiceProvider.BROWSER);
        String streamId = streamId(session);
        finishOnClose(session, sessionId, tenantId, provider, streamId, status);
        realtimeSessionClient.unbindOutput(sessionId);
        turnCoordinator.release(sessionId);
        bankingVoiceAgentService.endSession(sessionId);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        String sessionId = String.valueOf(session.getAttributes().getOrDefault("bankSessionId", session.getId()));
        String tenantId = String.valueOf(session.getAttributes().getOrDefault("tenantId", CallSession.DEFAULT_TENANT_ID));
        VoiceProvider provider = (VoiceProvider) session.getAttributes()
                .getOrDefault("voiceProvider", VoiceProvider.BROWSER);
        String streamId = streamId(session);
        String reason = exception == null || exception.getMessage() == null
                ? "websocket transport error"
                : exception.getMessage();
        streamLifecycleService.failed(
                tenantId, sessionId, provider, streamId, null, reason, Instant.now(), "transport-error:" + streamId);
        log.warn("Voice media stream failed session={} provider={} streamId={} reason={}",
                sessionId, provider, streamId, reason);
    }

    private void sendRealtimeEvent(
            WebSocketSession session,
            VoiceProvider provider,
            com.holos.realtime.RealtimeOutputEvent event
    ) {
        if (!session.isOpen()) {
            return;
        }
        String turnSessionId = String.valueOf(
                session.getAttributes().getOrDefault("bankSessionId", session.getId()));

        if ("interrupted".equals(event.type())) {
            // The customer barged in. Twilio buffers outbound media and plays it in order, so the
            // buffer must be emptied explicitly or they hear the tail of the response they cut off.
            // https://www.twilio.com/docs/voice/media-streams/websocket-messages
            if (provider == VoiceProvider.TWILIO) {
                String streamSid = String.valueOf(session.getAttributes().getOrDefault("streamSid", ""));
                if (!streamSid.isBlank()) {
                    sendJson(session, Map.of("event", "clear", "streamSid", streamSid));
                }
            } else {
                sendJson(session, Map.of("event", "interrupted", "sessionId", turnSessionId));
            }
            return;
        }

        if ("input_transcript".equals(event.type())) {
            // A cascaded provider (media-runtime) has finished transcribing the caller's turn.
            // Unlike OpenAI Realtime's own "transcript" event — which describes what the agent
            // itself is saying, purely for logging — this is the caller's utterance, and it is what
            // actually has to reach orchestration. See runOrchestration's javadoc for why nothing
            // called it from a provider event before this.
            if (event.data() != null && !event.data().isBlank()) {
                runOrchestration(session, turnSessionId, provider, event.data());
            }
            return;
        }

        if ("audio".equals(event.type()) && !turnCoordinator.isAgentAudioAllowed(turnSessionId)) {
            // The customer has the floor. Audio buffered from the interrupted turn is dropped
            // rather than played over them.
            return;
        }
        if ("audio".equals(event.type()) && provider == VoiceProvider.TWILIO) {
            String streamSid = String.valueOf(session.getAttributes().getOrDefault("streamSid", ""));
            if (streamSid.isBlank()) {
                log.warn("Cannot send realtime provider audio to Twilio before streamSid is known");
                return;
            }
            if (session.getAttributes().putIfAbsent("firstOutboundAudioLogged", true) == null) {
                log.info("Sending first realtime provider audio frame to Twilio stream session={} streamSid={} payloadBytesBase64={}",
                        session.getAttributes().getOrDefault("bankSessionId", session.getId()),
                        streamSid,
                        event.data().length());
            }
            sendJson(session, Map.of(
                    "event", "media",
                    "streamSid", streamSid,
                    "media", Map.of("payload", event.data())
            ));
            return;
        }
        sendJson(session, Map.of(
                "event", event.type(),
                "data", event.data()
        ));
    }

    /**
     * The one new entry point this slice adds: {@code {"event":"flow.utterance","agentVersionId":
     * "ver_...","text":"..."}}, driving a {@code CONVERSATION_FLOW} agent through
     * {@link ConversationFlowRunner} exactly the way the existing branches below drive a
     * hand-coded workflow through {@code BankingVoiceAgentService} — parallel to that path, not
     * merged into it. {@code agentVersionId} is supplied on every message rather than remembered on
     * the session, matching {@link ConversationFlowRunner}'s own documented limitation: there is no
     * tenant-level "active production agent" concept yet for a session to resolve one on its own.
     */
    private void handleFlowUtterance(WebSocketSession socketSession, String sessionId, VoiceProvider provider, JsonNode json) {
        String agentVersionId = json.path("agentVersionId").asText("");
        String rawText = json.path("text").asText("");
        if (agentVersionId.isBlank() || rawText.isBlank()) {
            sendJson(socketSession, Map.of(
                    "event", "ignored",
                    "sessionId", sessionId,
                    "reason", "flow.utterance requires agentVersionId and non-blank text."
            ));
            return;
        }

        Optional<CallSession> callSession = bankingVoiceAgentService.findSession(sessionId);
        if (callSession.isEmpty()) {
            sendJson(socketSession, Map.of(
                    "event", "ignored",
                    "sessionId", sessionId,
                    "reason", "No active session. Send a start event first."
            ));
            return;
        }
        CallSession activeSession = callSession.get();

        String redactedText = transcriptRedactor.redact(rawText);
        activeSession.appendRedactedTranscript("customer", redactedText);

        FlowExecutionResult result;
        try {
            result = conversationFlowRunner.handleUtterance(activeSession, agentVersionId, rawText, redactedText);
        } catch (IllegalArgumentException exception) {
            // Unknown version, wrong agent type — a caller mistake, not a call failure; told plainly
            // rather than surfaced as an unhandled error.
            sendJson(socketSession, Map.of(
                    "event", "ignored",
                    "sessionId", sessionId,
                    "reason", exception.getMessage()
            ));
            return;
        }

        String message = result.workflowResult().spokenMessage();
        activeSession.appendRedactedTranscript("agent", message);
        realtimeSessionClient.sendAgentText(activeSession, message);
        if (provider == VoiceProvider.BROWSER) {
            sendJson(socketSession, Map.of(
                    "event", "flow.turn",
                    "sessionId", sessionId,
                    "status", result.workflowResult().status().name(),
                    "message", message,
                    "flowComplete", result.flowComplete()
            ));
        }
    }

    private void handleDtmf(
            WebSocketSession socketSession,
            String sessionId,
            VoiceProvider provider,
            String digit
    ) {
        if (digit.isBlank()) {
            return;
        }
        StringBuilder digits = (StringBuilder) socketSession.getAttributes()
                .computeIfAbsent("secureOtpDigits", ignored -> new StringBuilder());
        if ("#".equals(digit)) {
            if (digits.length() == 6) {
                verifyDtmfOtp(socketSession, sessionId, provider, digits.toString());
            }
            digits.setLength(0);
            return;
        }
        if (digit.matches("\\d") && digits.length() < 6) {
            digits.append(digit);
        }
        if (digits.length() == 6) {
            verifyDtmfOtp(socketSession, sessionId, provider, digits.toString());
            digits.setLength(0);
        }
    }

    private void verifyDtmfOtp(
            WebSocketSession socketSession,
            String sessionId,
            VoiceProvider provider,
            String otpCode
    ) {
        AgentTurn turn = bankingVoiceAgentService.handleSecureOtp(sessionId, otpCode);
        if (provider == VoiceProvider.BROWSER) {
            sendJson(socketSession, VoiceStreamResponse.agentTurn(sessionId, turn));
        }
    }

    private void startSessionIfNeeded(
            WebSocketSession socketSession,
            String sessionId,
            String caller,
            String deviceId,
            VoiceProvider provider,
            String tenantId,
            String agentId
    ) {
        String startedSessionId = (String) socketSession.getAttributes().get("startedBankSessionId");
        if (sessionId.equals(startedSessionId)) {
            return;
        }
        if (startedSessionId != null) {
            realtimeSessionClient.unbindOutput(startedSessionId);
            bankingVoiceAgentService.endSession(startedSessionId);
        }
        socketSession.getAttributes().put("bankSessionId", sessionId);
        socketSession.getAttributes().put("caller", caller);
        socketSession.getAttributes().put("deviceId", deviceId);
        socketSession.getAttributes().put("tenantId", tenantId);
        socketSession.getAttributes().put("voiceProvider", provider);
        socketSession.getAttributes().put("startedBankSessionId", sessionId);
        if (!CallSession.DEFAULT_TENANT_ID.equals(tenantId)) {
            tenantOnboardingService.requireActive(tenantId);
        }
        CallSession startedSession =
                bankingVoiceAgentService.startSession(sessionId, caller, deviceId, provider.name(), tenantId, agentId);
        // Reaching this event for TWILIO/EXOTEL is itself proof the consent-disclosure <Say> was
        // already delivered: VoiceCallController.twimlFor is the only source of a TwiML/ExoML
        // response containing <Connect><Stream>, and it always puts that <Say> immediately before
        // it in the same document -- Twilio/Exotel execute verbs in order, so this WebSocket could
        // not have connected without it having played first. markRecordingProceeded is the separate,
        // narrower claim that the caller didn't hang up during it and audio genuinely started
        // flowing; both are marked here (not in twimlFor) because that method's own CallSession is
        // discarded and replaced by this one the moment the stream connects -- see its javadoc.
        if (startedSession != null && (provider == VoiceProvider.TWILIO || provider == VoiceProvider.EXOTEL)) {
            startedSession.markConsentDisclosed();
            startedSession.markRecordingProceeded();
        }
        turnCoordinator.register(sessionId);
        realtimeSessionClient.bindOutput(sessionId, event -> sendRealtimeEvent(
                socketSession,
                (VoiceProvider) socketSession.getAttributes().getOrDefault("voiceProvider", provider),
                event
        ));
    }

    private void sendStreamGreetingIfNeeded(WebSocketSession socketSession, String sessionId) {
        if (socketSession.getAttributes().putIfAbsent("streamGreetingSent", true) != null) {
            return;
        }
        bankingVoiceAgentService.findSession(sessionId)
                .ifPresent(callSession -> realtimeSessionClient.sendAgentText(
                        callSession,
                        "Welcome to Holos. I can help with balances, cards, loans, and safe handoff to a specialist."
                ));
    }

    private void stopStream(
            WebSocketSession session,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            String reason,
            String providerEventId
    ) {
        String tenantId = String.valueOf(session.getAttributes().getOrDefault("tenantId", CallSession.DEFAULT_TENANT_ID));
        streamLifecycleService.stopped(
                tenantId, sessionId, provider, streamId, null, reason, Instant.now(), providerEventId);
    }

    private void finishOnClose(
            WebSocketSession session,
            String sessionId,
            String tenantId,
            VoiceProvider provider,
            String streamId,
            CloseStatus closeStatus
    ) {
        Optional<com.holos.telephony.stream.TelephonyStreamLifecycle> current =
                streamLifecycleService.find(tenantId, provider, streamId);
        if (current.isEmpty()) {
            streamLifecycleService.failed(
                    tenantId, sessionId, provider, streamId, null,
                    "stream closed before a start callback was received",
                    Instant.now(), "close-before-start:" + streamId);
            return;
        }
        if (current.get().isTerminal()) {
            return;
        }
        boolean normal = closeStatus != null && closeStatus.getCode() == CloseStatus.NORMAL.getCode();
        if (normal) {
            streamLifecycleService.stopped(
                    tenantId, sessionId, provider, streamId, null,
                    closeStatus.getReason(), Instant.now(), "close-stop:" + streamId);
        } else {
            streamLifecycleService.failed(
                    tenantId, sessionId, provider, streamId, null,
                    closeStatus == null ? "stream closed unexpectedly" : closeStatus.getReason(),
                    Instant.now(), "close-failed:" + streamId);
        }
    }

    private String streamId(WebSocketSession session) {
        Object streamSid = session.getAttributes().get("streamSid");
        return streamSid == null || String.valueOf(streamSid).isBlank()
                ? session.getId()
                : String.valueOf(streamSid);
    }

    private JsonNode readJson(String payload) throws JsonProcessingException {
        if (payload == null || payload.isBlank()) {
            return objectMapper.createObjectNode();
        }
        return objectMapper.readTree(payload);
    }

    private void sendJson(WebSocketSession session, Map<String, Object> payload) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to send voice stream response", ex);
        }
    }

    private VoiceProvider provider(String value) {
        if (value == null || value.isBlank()) {
            return VoiceProvider.BROWSER;
        }
        try {
            return VoiceProvider.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return VoiceProvider.BROWSER;
        }
    }

    private String queryParam(WebSocketSession session, String name, String fallback) {
        URI uri = session.getUri();
        if (uri == null) {
            return fallback;
        }
        String value = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
