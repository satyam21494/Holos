package com.holos.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.protobuf.ByteString;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.conversation.TurnPhase;
import com.holos.domain.CallSession;
import com.holos.media.v1.AudioOut;
import com.holos.media.v1.BargeIn;
import com.holos.media.v1.ClientMessage;
import com.holos.media.v1.EndSessionRequest;
import com.holos.media.v1.EndSessionResponse;
import com.holos.media.v1.FinalTranscript;
import com.holos.media.v1.MediaError;
import com.holos.media.v1.MediaEvent;
import com.holos.media.v1.MediaRuntimeGrpc;
import com.holos.media.v1.StartSessionRequest;
import com.holos.media.v1.StartSessionResponse;
import com.holos.media.v1.TurnBoundary;
import com.holos.tenant.market.TenantMarketProfileProperties;
import com.holos.tenant.market.TenantMarketProfileProvider;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Proves {@link MediaRuntimeRealtimeSessionClient}'s own translation logic — deterministically and
 * without a Python dependency, against a minimal fake servicer built for this test. The wire
 * contract itself (do the Java and Python codegen outputs actually agree) is proved separately by
 * {@code MediaRuntimeCrossLanguageTest}; this test is about what this class does with the events
 * once they arrive.
 *
 * <p>Both the in-process server and channel run on a direct executor, so calling the fake servicer
 * delivers to this client's callbacks synchronously on the calling thread — no polling or timeouts
 * needed to observe an effect.
 */
class MediaRuntimeRealtimeSessionClientTest {

    private Server server;
    private ManagedChannel channel;
    private FakeServicer fakeServicer;
    private TurnCoordinator turnCoordinator;
    private MediaRuntimeRealtimeSessionClient client;
    private final List<RealtimeOutputEvent> received = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        String serverName = "media-runtime-test-" + UUID.randomUUID();
        fakeServicer = new FakeServicer();
        server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(fakeServicer)
                .build()
                .start();
        channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();

        turnCoordinator = new TurnCoordinator(new AgentProperties());
        MarketSttTtsProviderSelector providerSelector = new MarketSttTtsProviderSelector(
                new TenantMarketProfileProvider(new TenantMarketProfileProperties()));
        client = new MediaRuntimeRealtimeSessionClient(turnCoordinator, providerSelector, channel);
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void startingASessionRegistersItWithTheMediaRuntime() {
        CallSession session = session("call-1");

        client.startSession(session, "instructions");

        assertThat(fakeServicer.lastStartRequest.getCallId()).isEqualTo("call-1");
        assertThat(fakeServicer.lastStartRequest.getTenantId()).isEqualTo("metro-power");
        // An unconfigured tenant defaults to MarketProfile.INDIA (TenantMarketProfileProvider's own
        // default) -> Sarvam for both STT and TTS.
        assertThat(fakeServicer.lastStartRequest.getStt().getProvider()).isEqualTo("sarvam");
        assertThat(fakeServicer.lastStartRequest.getTts().getProvider()).isEqualTo("sarvam");
    }

    @Test
    void aFinalTranscriptIsSurfacedAsAnInputTranscriptEvent() {
        CallSession session = session("call-2");
        client.startSession(session, "instructions");
        client.bindOutput(session.getSessionId(), received::add);

        fakeServicer.push(MediaEvent.newBuilder()
                .setFinalTranscript(FinalTranscript.newBuilder().setText("my bill is high").setConfidence(0.9f))
                .build());

        assertThat(eventOfType("input_transcript").data()).isEqualTo("my bill is high");
    }

    @Test
    void aBargeInCancelsTheAgentTurnThroughTurnCoordinator() {
        CallSession session = session("call-3");
        client.startSession(session, "instructions");
        client.bindOutput(session.getSessionId(), received::add);
        turnCoordinator.beginAgentTurn(session.getSessionId());

        fakeServicer.push(MediaEvent.newBuilder()
                .setBargeIn(BargeIn.newBuilder().setAtFrame(3))
                .build());

        assertThat(turnCoordinator.phase(session.getSessionId())).isEqualTo(TurnPhase.LISTENING);
        assertThat(eventOfType("interrupted")).isNotNull();
    }

    @Test
    void aTurnBoundaryIsSurfacedButDoesNotByItselfCallOrchestration() {
        // What happens on a turn boundary is a later, separate wiring decision (see the class
        // javadoc) — this test pins that the client only reports the fact.
        CallSession session = session("call-4");
        client.startSession(session, "instructions");
        client.bindOutput(session.getSessionId(), received::add);

        fakeServicer.push(MediaEvent.newBuilder()
                .setTurnBoundary(TurnBoundary.newBuilder().setCallerFinished(true))
                .build());

        assertThat(eventOfType("turn_boundary")).isNotNull();
    }

    @Test
    void audioOutIsBase64EncodedForTheExistingDownstreamAudioHandling() {
        // "audio" is the same RealtimeOutputEvent type OpenAiRealtimeSessionClient already emits,
        // so whatever forwards it to the telephony transport today needs no change once this
        // provider is actually selected.
        CallSession session = session("call-5");
        client.startSession(session, "instructions");
        client.bindOutput(session.getSessionId(), received::add);
        byte[] pcm = new byte[]{1, 2, 3, 4};

        fakeServicer.push(MediaEvent.newBuilder()
                .setAudioOut(AudioOut.newBuilder().setPcm16(ByteString.copyFrom(pcm)).setIsFinalChunk(true))
                .build());

        assertThat(Base64.getDecoder().decode(eventOfType("audio").data())).isEqualTo(pcm);
    }

    @Test
    void aMediaErrorIsSurfacedAsAnErrorEvent() {
        CallSession session = session("call-6");
        client.startSession(session, "instructions");
        client.bindOutput(session.getSessionId(), received::add);

        fakeServicer.push(MediaEvent.newBuilder()
                .setError(MediaError.newBuilder().setMessage("provider unavailable").setRecoverable(true))
                .build());

        assertThat(eventOfType("error").data()).isEqualTo("provider unavailable");
    }

    @Test
    void sendingAgentTextForwardsItAsASynthesizeRequest() {
        CallSession session = session("call-7");
        client.startSession(session, "instructions");

        client.sendAgentText(session, "your bill is 1,200 rupees");

        assertThat(fakeServicer.receivedSynthesize).containsExactly("your bill is 1,200 rupees");
    }

    @Test
    void sendingAudioForwardsItAsAnAudioFrameWithAnIncrementingSequence() {
        CallSession session = session("call-7b");
        client.startSession(session, "instructions");

        client.sendAudio(session.getSessionId(), Base64.getEncoder().encodeToString(new byte[]{9, 9}));
        client.sendAudio(session.getSessionId(), Base64.getEncoder().encodeToString(new byte[]{9, 9}));

        assertThat(fakeServicer.receivedAudioSequences).containsExactly(1L, 2L);
    }

    @Test
    void endingASessionCallsEndSessionOnTheMediaRuntime() {
        CallSession session = session("call-8");
        client.startSession(session, "instructions");

        client.endSession(session);

        assertThat(fakeServicer.endedSessionIds).hasSize(1);
    }

    @Test
    void aFailureEndingTheProviderSideSessionDoesNotPropagate() {
        fakeServicer.failEndSession = true;
        CallSession session = session("call-9");
        client.startSession(session, "instructions");

        // Must not throw: a provider-side cleanup failure is never the reason a call fails to end.
        client.endSession(session);
    }

    private RealtimeOutputEvent eventOfType(String type) {
        return received.stream().filter(event -> event.type().equals(type)).findFirst().orElseThrow();
    }

    private CallSession session(String sessionId) {
        return new CallSession(sessionId, "+15551234567", "metro-power");
    }

    /** A minimal, in-JVM stand-in for the Python media runtime, built only for this test. */
    private static final class FakeServicer extends MediaRuntimeGrpc.MediaRuntimeImplBase {
        private StartSessionRequest lastStartRequest;
        private final List<String> endedSessionIds = new CopyOnWriteArrayList<>();
        private final List<String> receivedSynthesize = new CopyOnWriteArrayList<>();
        private final List<Long> receivedAudioSequences = new CopyOnWriteArrayList<>();
        private StreamObserver<MediaEvent> responseObserver;
        private boolean failEndSession;

        void push(MediaEvent event) {
            if (responseObserver != null) {
                responseObserver.onNext(event);
            }
        }

        @Override
        public void startSession(StartSessionRequest request, StreamObserver<StartSessionResponse> responseObserver) {
            this.lastStartRequest = request;
            responseObserver.onNext(StartSessionResponse.newBuilder()
                    .setSessionId("media-session-" + request.getCallId())
                    .build());
            responseObserver.onCompleted();
        }

        @Override
        public StreamObserver<ClientMessage> streamAudio(StreamObserver<MediaEvent> responseObserver) {
            this.responseObserver = responseObserver;
            return new StreamObserver<>() {
                @Override
                public void onNext(ClientMessage clientMessage) {
                    if (clientMessage.hasSynthesize()) {
                        receivedSynthesize.add(clientMessage.getSynthesize().getText());
                    } else if (clientMessage.hasAudioFrame()) {
                        receivedAudioSequences.add(clientMessage.getAudioFrame().getSequence());
                    }
                }

                @Override
                public void onError(Throwable throwable) {
                }

                @Override
                public void onCompleted() {
                    responseObserver.onCompleted();
                }
            };
        }

        @Override
        public void endSession(EndSessionRequest request, StreamObserver<EndSessionResponse> responseObserver) {
            if (failEndSession) {
                responseObserver.onError(new RuntimeException("simulated failure"));
                return;
            }
            endedSessionIds.add(request.getSessionId());
            responseObserver.onNext(EndSessionResponse.newBuilder().build());
            responseObserver.onCompleted();
        }
    }
}
