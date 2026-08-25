package com.holos.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.ConversationFlowRunner;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.conversation.TurnPhase;
import com.holos.domain.AgentTurn;
import com.holos.domain.CallIntent;
import com.holos.realtime.RealtimeOutputEvent;
import com.holos.realtime.RealtimeSessionClient;
import com.holos.service.BankingVoiceAgentService;
import com.holos.service.TranscriptRedactor;
import com.holos.tenant.TenantOnboardingService;
import com.holos.telephony.stream.TelephonyStreamLifecycleService;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;

/**
 * The wiring this session adds: a realtime provider's {@code "input_transcript"} output event —
 * previously only ever emitted by {@code MediaRuntimeRealtimeSessionClient} — now reaches
 * orchestration the same way text typed directly over the browser demo WebSocket already does.
 *
 * <p>Uses a fake {@link RealtimeSessionClient} that records the sink passed to {@code bindOutput},
 * so a test can push a {@link RealtimeOutputEvent} through it exactly the way a real provider would,
 * without needing a real gRPC connection — that wire-level behaviour is already proved by
 * {@code MediaRuntimeRealtimeSessionClientTest}. This test is about what happens next.
 */
class BankMediaStreamHandlerTest {

    private static final String TENANT = "metro-power";

    private BankingVoiceAgentService bankingVoiceAgentService;
    private FakeRealtimeSessionClient realtimeSessionClient;
    private TurnCoordinator turnCoordinator;
    private ConversationFlowRunner conversationFlowRunner;
    private BankMediaStreamHandler handler;
    private final java.util.concurrent.atomic.AtomicReference<com.holos.domain.CallSession> lastStartedSession =
            new java.util.concurrent.atomic.AtomicReference<>();

    @BeforeEach
    void setUp() {
        bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        when(bankingVoiceAgentService.handleCustomerUtterance(any(), any()))
                .thenReturn(new AgentTurn("ok", CallIntent.GENERAL_SUPPORT, false, null, null, null, null));
        when(bankingVoiceAgentService.startSession(any(), any(), any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    com.holos.domain.CallSession session = new com.holos.domain.CallSession(
                            invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(4));
                    lastStartedSession.set(session);
                    return session;
                });
        realtimeSessionClient = new FakeRealtimeSessionClient();
        turnCoordinator = new TurnCoordinator(new AgentProperties());
        conversationFlowRunner = mock(ConversationFlowRunner.class);
        TenantOnboardingService tenantOnboardingService = mock(TenantOnboardingService.class);
        TelephonyStreamLifecycleService streamLifecycleService = mock(TelephonyStreamLifecycleService.class);

        handler = new BankMediaStreamHandler(
                bankingVoiceAgentService,
                realtimeSessionClient,
                new ObjectMapper(),
                tenantOnboardingService,
                turnCoordinator,
                conversationFlowRunner,
                new TranscriptRedactor(),
                streamLifecycleService
        );
    }

    @Test
    void anInputTranscriptEventRunsOrchestrationTheSameAsTypedText() {
        FakeWebSocketSession session = new FakeWebSocketSession("call-1");
        handler.afterConnectionEstablished(session);

        realtimeSessionClient.push("call-1", new RealtimeOutputEvent("input_transcript", "my bill is high"));

        verify(bankingVoiceAgentService).handleCustomerUtterance("call-1", "my bill is high");
        assertThat(turnCoordinator.phase("call-1")).isEqualTo(TurnPhase.AGENT_SPEAKING);
    }

    @Test
    void aBlankInputTranscriptDoesNotRunOrchestration() {
        FakeWebSocketSession session = new FakeWebSocketSession("call-2");
        handler.afterConnectionEstablished(session);

        realtimeSessionClient.push("call-2", new RealtimeOutputEvent("input_transcript", "  "));

        verify(bankingVoiceAgentService, never()).handleCustomerUtterance(eq("call-2"), any());
    }

    @Test
    void aTurnBoundaryEventDoesNotByItselfRunOrchestration() {
        // Matches the deliberate boundary documented on MediaRuntimeRealtimeSessionClient: surfacing
        // that the caller finished is not the same decision as calling orchestration.
        FakeWebSocketSession session = new FakeWebSocketSession("call-3");
        handler.afterConnectionEstablished(session);

        realtimeSessionClient.push("call-3", new RealtimeOutputEvent("turn_boundary", "call-3"));

        verify(bankingVoiceAgentService, never()).handleCustomerUtterance(any(), any());
    }

    @Test
    void aTwilioStartEventWithTenantAndAgentParametersThreadsBothIntoStartSession() throws Exception {
        // The bug this guards against: VoiceCallController resolves tenant/agent from the dialed
        // number and uses it for the HTTP webhook's own startSession call, but the real live call
        // is actually driven by *this* event -- the media WebSocket's "start" event, which creates
        // a second, distinct CallSession for the same call id and overwrites the first one. Without
        // tenantId/agentId threaded through here, that resolution was silently discarded the moment
        // a real call's media stream connected.
        FakeWebSocketSession session = new FakeWebSocketSession("ws-conn-1");
        handler.afterConnectionEstablished(session);

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"start\",\"start\":{\"callSid\":\"call-twilio-1\",\"streamSid\":\"MZ1\","
                        + "\"customParameters\":{\"sessionId\":\"call-twilio-1\",\"caller\":\"+15559998888\","
                        + "\"provider\":\"TWILIO\",\"tenantId\":\"acme-utilities-demo\",\"agentId\":\"agt_utilities\"}}}"));

        verify(bankingVoiceAgentService).startSession(
                "call-twilio-1", "+15559998888", "", "TWILIO", "acme-utilities-demo", "agt_utilities");
    }

    @Test
    void aTwilioStartEventMarksConsentDisclosedAndRecordingProceededOnTheSurvivingSession() throws Exception {
        // Regression guard for a bug found live-verifying the fix above: marking these flags inside
        // VoiceCallController.twimlFor doesn't work, because that method's CallSession is exactly the
        // one this "start" event replaces -- a mark made there is silently lost. Both must land on
        // the object THIS handler creates and that actually gets persisted at call end.
        FakeWebSocketSession session = new FakeWebSocketSession("ws-conn-consent");

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"start\",\"start\":{\"callSid\":\"call-twilio-consent\",\"streamSid\":\"MZc\","
                        + "\"customParameters\":{\"sessionId\":\"call-twilio-consent\",\"caller\":\"+15559998888\","
                        + "\"provider\":\"TWILIO\"}}}"));

        assertThat(lastStartedSession.get().isConsentDisclosed()).isTrue();
        assertThat(lastStartedSession.get().isRecordingProceeded()).isTrue();
    }

    @Test
    void aBrowserSessionIsNotMarkedAsHavingReceivedAConsentDisclosureItNeverGot() throws Exception {
        // The browser demo has no server-rendered <Say> disclosure equivalent -- marking it here
        // would be exactly the same kind of fabrication this fix removes elsewhere.
        FakeWebSocketSession session = new FakeWebSocketSession("ws-conn-browser");

        handler.afterConnectionEstablished(session);

        assertThat(lastStartedSession.get().isConsentDisclosed()).isFalse();
        assertThat(lastStartedSession.get().isRecordingProceeded()).isFalse();
    }

    @Test
    void aTwilioStartEventWithNoAgentParameterPassesNullRatherThanAFabricatedValue() throws Exception {
        FakeWebSocketSession session = new FakeWebSocketSession("ws-conn-2");
        handler.afterConnectionEstablished(session);

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"start\",\"start\":{\"callSid\":\"call-twilio-2\",\"streamSid\":\"MZ2\","
                        + "\"customParameters\":{\"sessionId\":\"call-twilio-2\",\"caller\":\"+15559998888\","
                        + "\"provider\":\"TWILIO\",\"tenantId\":\"acme-utilities-demo\"}}}"));

        verify(bankingVoiceAgentService).startSession(
                "call-twilio-2", "+15559998888", "", "TWILIO", "acme-utilities-demo", null);
    }

    @Test
    void typedTextOverTheWebsocketStillRunsOrchestration() throws Exception {
        // The pre-existing browser-demo path must keep working unchanged.
        FakeWebSocketSession session = new FakeWebSocketSession("call-4");
        handler.afterConnectionEstablished(session);

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"utterance\",\"text\":\"what is my balance\"}"));

        verify(bankingVoiceAgentService).handleCustomerUtterance("call-4", "what is my balance");
    }

    @Test
    void aFlowUtteranceEventRunsThroughConversationFlowRunnerAndSpeaksTheResult() throws Exception {
        FakeWebSocketSession session = new FakeWebSocketSession("call-5");
        handler.afterConnectionEstablished(session);
        com.holos.domain.CallSession callSession =
                new com.holos.domain.CallSession("call-5", "+15551234567", TENANT);
        when(bankingVoiceAgentService.findSession("call-5")).thenReturn(java.util.Optional.of(callSession));
        com.holos.workflow.WorkflowResult workflowResult = com.holos.workflow.WorkflowResult.completed(
                "your reading has been submitted", "rdg_1", java.util.Map.of());
        when(conversationFlowRunner.handleUtterance(eq(callSession), eq("ver_abc"), any(), any()))
                .thenReturn(new com.holos.agent.FlowExecutionResult(workflowResult, null, true));

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"flow.utterance\",\"agentVersionId\":\"ver_abc\",\"text\":\"48900\"}"));

        verify(conversationFlowRunner).handleUtterance(eq(callSession), eq("ver_abc"), eq("48900"), eq("48900"));
        assertThat(realtimeSessionClient.sentAgentText).containsExactly("your reading has been submitted");
        assertThat(callSession.getRedactedTranscript())
                .anySatisfy(line -> assertThat(line).contains("your reading has been submitted"));
    }

    @Test
    void aFlowUtteranceWithNoActiveSessionIsIgnoredRatherThanThrowing() throws Exception {
        FakeWebSocketSession session = new FakeWebSocketSession("call-6");
        handler.afterConnectionEstablished(session);
        when(bankingVoiceAgentService.findSession("call-6")).thenReturn(java.util.Optional.empty());

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"flow.utterance\",\"agentVersionId\":\"ver_abc\",\"text\":\"hello\"}"));

        verify(conversationFlowRunner, never()).handleUtterance(any(), any(), any(), any());
    }

    @Test
    void aFlowUtteranceForAnUnknownVersionIsIgnoredRatherThanBreakingTheCall() throws Exception {
        FakeWebSocketSession session = new FakeWebSocketSession("call-7");
        handler.afterConnectionEstablished(session);
        com.holos.domain.CallSession callSession =
                new com.holos.domain.CallSession("call-7", "+15551234567", TENANT);
        when(bankingVoiceAgentService.findSession("call-7")).thenReturn(java.util.Optional.of(callSession));
        when(conversationFlowRunner.handleUtterance(any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Unknown agent version: ver_missing"));

        handler.handleTextMessage(session, new org.springframework.web.socket.TextMessage(
                "{\"event\":\"flow.utterance\",\"agentVersionId\":\"ver_missing\",\"text\":\"hello\"}"));

        assertThat(realtimeSessionClient.sentAgentText).isEmpty();
    }

    /** Records the sink bound for each session so a test can push events through it directly. */
    private static final class FakeRealtimeSessionClient implements RealtimeSessionClient {
        private final Map<String, Consumer<RealtimeOutputEvent>> sinks = new HashMap<>();
        private final java.util.List<String> sentAgentText = new java.util.ArrayList<>();

        void push(String sessionId, RealtimeOutputEvent event) {
            Consumer<RealtimeOutputEvent> sink = sinks.get(sessionId);
            if (sink != null) {
                sink.accept(event);
            }
        }

        @Override
        public void startSession(com.holos.domain.CallSession session, String systemInstructions) {
        }

        @Override
        public void sendAgentText(com.holos.domain.CallSession session, String text) {
            sentAgentText.add(text);
        }

        @Override
        public void endSession(com.holos.domain.CallSession session) {
        }

        @Override
        public void bindOutput(String sessionId, Consumer<RealtimeOutputEvent> outputSink) {
            sinks.put(sessionId, outputSink);
        }

        @Override
        public void unbindOutput(String sessionId) {
            sinks.remove(sessionId);
        }
    }

    /** A minimal fake session — real attribute storage, no real network I/O. */
    private static final class FakeWebSocketSession implements WebSocketSession {
        private final String id;
        private final Map<String, Object> attributes = new HashMap<>();
        private final AtomicReference<Boolean> open = new AtomicReference<>(true);

        private FakeWebSocketSession(String sessionId) {
            this.id = sessionId;
            attributes.put("bankSessionId", sessionId);
            attributes.put("caller", "+15551234567");
            attributes.put("deviceId", "");
            attributes.put("tenantId", TENANT);
            attributes.put("voiceProvider", com.holos.voice.VoiceProvider.BROWSER);
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public URI getUri() {
            return URI.create("ws://localhost/ws?sessionId=" + id + "&tenantId=" + TENANT);
        }

        @Override
        public org.springframework.http.HttpHeaders getHandshakeHeaders() {
            return new org.springframework.http.HttpHeaders();
        }

        @Override
        public Map<String, Object> getAttributes() {
            return attributes;
        }

        @Override
        public java.security.Principal getPrincipal() {
            return null;
        }

        @Override
        public java.net.InetSocketAddress getLocalAddress() {
            return null;
        }

        @Override
        public java.net.InetSocketAddress getRemoteAddress() {
            return null;
        }

        @Override
        public String getAcceptedProtocol() {
            return null;
        }

        @Override
        public void setTextMessageSizeLimit(int messageSizeLimit) {
        }

        @Override
        public int getTextMessageSizeLimit() {
            return 0;
        }

        @Override
        public void setBinaryMessageSizeLimit(int messageSizeLimit) {
        }

        @Override
        public int getBinaryMessageSizeLimit() {
            return 0;
        }

        @Override
        public java.util.List<org.springframework.web.socket.WebSocketExtension> getExtensions() {
            return java.util.List.of();
        }

        @Override
        public void sendMessage(org.springframework.web.socket.WebSocketMessage<?> message) {
            // Assertions in these tests are behavioural (was orchestration invoked?), not on the
            // JSON sent back over the socket, so this is intentionally a no-op rather than a spy.
        }

        @Override
        public boolean isOpen() {
            return open.get();
        }

        @Override
        public void close() {
            open.set(false);
        }

        @Override
        public void close(org.springframework.web.socket.CloseStatus status) {
            open.set(false);
        }
    }
}
