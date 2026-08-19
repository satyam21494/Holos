package com.holos.realtime;

import com.google.protobuf.ByteString;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.domain.CallSession;
import com.holos.media.v1.AudioFrame;
import com.holos.media.v1.ClientMessage;
import com.holos.media.v1.EndSessionRequest;
import com.holos.media.v1.MediaEvent;
import com.holos.media.v1.MediaRuntimeGrpc;
import com.holos.media.v1.ProviderBinding;
import com.holos.media.v1.StartSessionRequest;
import com.holos.media.v1.StartSessionResponse;
import com.holos.media.v1.SynthesizeText;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import java.util.Base64;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * {@link RealtimeSessionClient} backed by the media-runtime gRPC service (see
 * docs/holos-rebuild-plan.md §7). Disabled by default — {@code agent.realtime.provider=media-runtime}
 * switches it on; {@code mock} and {@code openai} remain the defaults nothing here changes.
 *
 * <p><b>This is a different shape of provider than {@link OpenAiRealtimeSessionClient}, and that
 * difference is deliberate, not incidental.</b> OpenAI Realtime is speech-to-speech: the model
 * decides what to say, and this platform's own workflows never see the turn. The media runtime is
 * cascaded — it only converts audio to text and text to audio (see the boundary rule in
 * {@code proto/media.proto}), so a caller's finished turn has to reach this platform's own
 * orchestration as text. That happens the same way an inbound transcript from any other source
 * already does: as an {@code "input_transcript"} {@link RealtimeOutputEvent}, for whatever is bound
 * to this session's output sink to act on. This class does not call
 * {@code BankingVoiceAgentService} directly — deciding when a transcript should become a call to
 * {@code handleCustomerUtterance} is a decision made where the existing telephony/browser handlers
 * already make it, not duplicated here.
 *
 * <p>{@code BargeIn} is the one media event this class acts on directly, by calling
 * {@link TurnCoordinator#onProviderDetectedSpeechStart}: the media runtime's turn detector has
 * already confirmed genuine speech the same way OpenAI's own voice-activity detector does, so this
 * mirrors exactly how {@link OpenAiRealtimeSessionClient} calls the same method for the same reason.
 *
 * <p>Not yet true: per-tenant *realtime provider* selection. {@code agent.realtime.provider}
 * (media-runtime vs. OpenAI Realtime vs. mock) is still a single, global choice today. What *is*
 * per-tenant, via {@link MarketSttTtsProviderSelector}: which STT/TTS vendor media-runtime itself
 * uses once this provider is selected (Sarvam for India, Deepgram/ElevenLabs for Global) — the same
 * market-routing shape {@code MarketRoutedSmsProviderPort} already established for SMS. Making
 * {@code agent.realtime.provider} itself per-tenant is part of the shadow-run and migration work
 * later in this stage, not something this class does on its own.
 */
@Component
@ConditionalOnProperty(name = "agent.realtime.provider", havingValue = "media-runtime")
public class MediaRuntimeRealtimeSessionClient implements RealtimeSessionClient {

    private static final Logger log = LoggerFactory.getLogger(MediaRuntimeRealtimeSessionClient.class);

    private final TurnCoordinator turnCoordinator;
    private final MarketSttTtsProviderSelector providerSelector;
    private final ManagedChannel channel;
    private final MediaRuntimeGrpc.MediaRuntimeBlockingStub blockingStub;
    private final MediaRuntimeGrpc.MediaRuntimeStub asyncStub;

    private final Map<String, ActiveSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, Consumer<RealtimeOutputEvent>> outputSinks = new ConcurrentHashMap<>();

    /**
     * gRPC's async {@code StartSession} call can complete — success or failure — before the caller
     * has had a chance to call {@link #bindOutput}: {@code startSession} is fire-and-forget by
     * design (see below), and the real caller's own {@code bindOutput} call happens a few lines of
     * Java later, which is not a real guarantee against a fast network reply or a same-thread
     * executor. An event with no sink bound yet is buffered here rather than dropped, and flushed in
     * order the moment a sink does bind. Without this, a candidate connection failure — the one
     * thing a shadow-run exists to surface — could be lost to a timing race instead of reported.
     */
    private final Map<String, Queue<RealtimeOutputEvent>> pendingEvents = new ConcurrentHashMap<>();

    @Autowired
    public MediaRuntimeRealtimeSessionClient(
            AgentProperties properties, TurnCoordinator turnCoordinator, MarketSttTtsProviderSelector providerSelector
    ) {
        this(
                turnCoordinator,
                providerSelector,
                ManagedChannelBuilder
                        .forAddress(
                                properties.getRealtime().getMediaRuntimeHost(),
                                properties.getRealtime().getMediaRuntimePort())
                        .usePlaintext()
                        .build()
        );
    }

    /** Test-visible: lets a test point this at an in-process server instead of a real network address. */
    MediaRuntimeRealtimeSessionClient(
            TurnCoordinator turnCoordinator, MarketSttTtsProviderSelector providerSelector, ManagedChannel channel
    ) {
        this.turnCoordinator = turnCoordinator;
        this.providerSelector = providerSelector;
        this.channel = channel;
        this.blockingStub = MediaRuntimeGrpc.newBlockingStub(channel);
        this.asyncStub = MediaRuntimeGrpc.newStub(channel);
    }

    /**
     * Shuts the gRPC channel down. {@code @PreDestroy} so this runs on ordinary Spring application
     * shutdown without a caller having to remember it — found the hard way: an early version of the
     * test suite for this class left channels open across test instances, and gRPC's own
     * "ManagedChannel garbage collected without being shut down" warning is exactly what a leaked
     * channel in production would also log.
     */
    @PreDestroy
    public void close() {
        channel.shutdown();
        try {
            if (!channel.awaitTermination(2, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
        } catch (InterruptedException exception) {
            channel.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void startSession(CallSession session, String systemInstructions) {
        String callId = session.getSessionId();
        String tenantId = session.getTenantId();
        StartSessionRequest request = StartSessionRequest.newBuilder()
                .setCallId(callId)
                .setTenantId(tenantId)
                .setStt(ProviderBinding.newBuilder().setProvider(providerSelector.sttProviderFor(tenantId)).build())
                .setTts(ProviderBinding.newBuilder().setProvider(providerSelector.ttsProviderFor(tenantId)).build())
                .build();

        // Deliberately the async stub, not the blocking one: this call must return quickly and let
        // the caller proceed to bindOutput, mirroring how OpenAiRealtimeSessionClient's own
        // WebSocket connect is async for the same reason. A blocking call here would report a fast
        // connection failure before bindOutput ever runs — see pendingEvents' javadoc for why that
        // is buffered against anyway, but returning quickly avoids relying on the buffer at all.
        asyncStub.startSession(request, new StreamObserver<>() {
            @Override
            public void onNext(StartSessionResponse response) {
                openStream(callId, response.getSessionId());
            }

            @Override
            public void onError(Throwable throwable) {
                log.error("Failed to start media-runtime session callId={}", callId, throwable);
                emit(callId, new RealtimeOutputEvent("error", "Media runtime session failed to start"));
            }

            @Override
            public void onCompleted() {
                // Unary call: onNext already delivered the response, if there was one.
            }
        });
    }

    private void openStream(String callId, String mediaSessionId) {
        ActiveSession active = new ActiveSession(mediaSessionId);
        sessions.put(callId, active);
        active.requestObserver = asyncStub.streamAudio(new StreamObserver<>() {
            @Override
            public void onNext(MediaEvent event) {
                handleMediaEvent(callId, event);
            }

            @Override
            public void onError(Throwable throwable) {
                log.warn("Media runtime stream error callId={}: {}", callId, throwable.getMessage());
                emit(callId, new RealtimeOutputEvent("error", "Media runtime stream error"));
            }

            @Override
            public void onCompleted() {
                // The server closed its half. Our half closes explicitly in endSession(); there is
                // nothing further to do here.
            }
        });

        log.info("Started media-runtime session callId={} mediaSessionId={}", callId, mediaSessionId);
    }

    @Override
    public void sendAgentText(CallSession session, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        ActiveSession active = sessions.get(session.getSessionId());
        if (active == null) {
            return;
        }
        active.requestObserver.onNext(ClientMessage.newBuilder()
                .setSynthesize(SynthesizeText.newBuilder()
                        .setSessionId(active.mediaSessionId)
                        .setText(text)
                        .build())
                .build());
    }

    @Override
    public void sendAudio(String sessionId, String base64Audio) {
        if (base64Audio == null || base64Audio.isBlank()) {
            return;
        }
        ActiveSession active = sessions.get(sessionId);
        if (active == null) {
            return;
        }
        byte[] pcm16 = Base64.getDecoder().decode(base64Audio);
        active.requestObserver.onNext(ClientMessage.newBuilder()
                .setAudioFrame(AudioFrame.newBuilder()
                        .setSessionId(active.mediaSessionId)
                        .setPcm16(ByteString.copyFrom(pcm16))
                        .setSequence(active.sequence.incrementAndGet())
                        .build())
                .build());
    }

    @Override
    public void bindOutput(String sessionId, Consumer<RealtimeOutputEvent> outputSink) {
        outputSinks.put(sessionId, outputSink);
        Queue<RealtimeOutputEvent> pending = pendingEvents.remove(sessionId);
        if (pending != null) {
            RealtimeOutputEvent event;
            while ((event = pending.poll()) != null) {
                outputSink.accept(event);
            }
        }
    }

    @Override
    public void unbindOutput(String sessionId) {
        outputSinks.remove(sessionId);
    }

    @Override
    public void endSession(CallSession session) {
        String callId = session.getSessionId();
        ActiveSession active = sessions.remove(callId);
        outputSinks.remove(callId);
        pendingEvents.remove(callId);
        if (active == null) {
            return;
        }
        try {
            active.requestObserver.onCompleted();
        } catch (Exception exception) {
            log.debug("Media runtime request stream already closed callId={}", callId);
        }
        try {
            blockingStub.endSession(EndSessionRequest.newBuilder()
                    .setSessionId(active.mediaSessionId)
                    .build());
        } catch (Exception exception) {
            // The session is being torn down either way; a provider-side cleanup failure must not
            // be the reason the call itself fails to end.
            log.warn("Failed to end media-runtime session callId={}: {}", callId, exception.getMessage());
        }
    }

    private void handleMediaEvent(String callId, MediaEvent event) {
        switch (event.getEventCase()) {
            case FINAL_TRANSCRIPT -> emit(callId, new RealtimeOutputEvent(
                    "input_transcript", event.getFinalTranscript().getText()));
            case PARTIAL_TRANSCRIPT -> emit(callId, new RealtimeOutputEvent(
                    "input_transcript_partial", event.getPartialTranscript().getText()));
            case TURN_BOUNDARY -> emit(callId, new RealtimeOutputEvent("turn_boundary", callId));
            case BARGE_IN -> turnCoordinator.onProviderDetectedSpeechStart(callId)
                    .ifPresent(interrupted -> emit(callId, new RealtimeOutputEvent("interrupted", callId)));
            case AUDIO_OUT -> emit(callId, new RealtimeOutputEvent(
                    "audio", Base64.getEncoder().encodeToString(event.getAudioOut().getPcm16().toByteArray())));
            case ERROR -> emit(callId, new RealtimeOutputEvent("error", event.getError().getMessage()));
            case EVENT_NOT_SET -> {
                // An empty MediaEvent from a future, additive contract version. Ignored rather than
                // erroring, matching the same forward-compatibility choice made on the Python side.
            }
        }
    }

    private void emit(String sessionId, RealtimeOutputEvent outputEvent) {
        Consumer<RealtimeOutputEvent> sink = outputSinks.get(sessionId);
        if (sink != null) {
            sink.accept(outputEvent);
        } else {
            pendingEvents.computeIfAbsent(sessionId, ignored -> new ConcurrentLinkedQueue<>()).add(outputEvent);
        }
    }

    private static final class ActiveSession {
        private final String mediaSessionId;
        private final AtomicLong sequence = new AtomicLong();
        private volatile StreamObserver<ClientMessage> requestObserver;

        private ActiveSession(String mediaSessionId) {
            this.mediaSessionId = mediaSessionId;
        }
    }
}
