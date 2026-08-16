package com.holos.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Starts the real Python media runtime as a subprocess and talks to it with the real
 * Java-generated gRPC stub — not two independently-mocked halves. This is the test that actually
 * matters for Stage 1: it proves the same {@code proto/media.proto} compiles to wire-compatible
 * code from two different codegen toolchains (protobuf-maven-plugin here, grpcio-tools in
 * media-runtime/), which is the one thing about this contract that unit tests on either side alone
 * cannot prove.
 *
 * <p>Skips cleanly, rather than failing, when the Python virtualenv has not been provisioned
 * (a plain {@code mvn test} on a machine that never ran {@code uv venv} under media-runtime/) —
 * this is deliberately not a hard CI requirement yet, since media-runtime/ has no CI wiring of its
 * own in this slice.
 */
class MediaRuntimeCrossLanguageTest {

    private static final int PORT = 50071;

    private Process serverProcess;
    private ManagedChannel channel;

    @BeforeEach
    void startPythonServer() throws Exception {
        Path repoRoot = Path.of(System.getProperty("user.dir"));
        Path python = repoRoot.resolve("media-runtime/.venv/bin/python");
        assumeTrue(Files.isExecutable(python), "media-runtime/.venv is not provisioned; skipping");

        ProcessBuilder builder = new ProcessBuilder(python.toString(), "-m", "holos_media.server")
                .directory(repoRoot.resolve("media-runtime").toFile())
                .redirectErrorStream(true);
        builder.environment().put("MEDIA_RUNTIME_PORT", String.valueOf(PORT));
        serverProcess = builder.start();

        channel = ManagedChannelBuilder.forAddress("127.0.0.1", PORT).usePlaintext().build();
        waitUntilReady();
    }

    @AfterEach
    void stopPythonServer() {
        if (channel != null) {
            channel.shutdownNow();
        }
        if (serverProcess != null) {
            serverProcess.destroy();
        }
    }

    @Test
    void aRealJavaClientAndARealPythonServerAgreeOnTheWireFormat() throws Exception {
        MediaRuntimeGrpc.MediaRuntimeBlockingStub blockingStub = MediaRuntimeGrpc.newBlockingStub(channel);
        StartSessionResponse started = blockingStub.startSession(StartSessionRequest.newBuilder()
                .setCallId("cross-lang-1")
                .setTenantId("metro-power")
                .setStt(ProviderBinding.newBuilder().setProvider("mock").build())
                .setTts(ProviderBinding.newBuilder().setProvider("mock").build())
                .build());

        assertThat(started.getSessionId()).isNotBlank();

        List<MediaEvent> events = new CopyOnWriteArrayList<>();
        CountDownLatch completed = new CountDownLatch(1);

        MediaRuntimeGrpc.MediaRuntimeStub asyncStub = MediaRuntimeGrpc.newStub(channel);
        StreamObserver<ClientMessage> requestObserver = asyncStub.streamAudio(new StreamObserver<>() {
            @Override
            public void onNext(MediaEvent event) {
                events.add(event);
            }

            @Override
            public void onError(Throwable throwable) {
                completed.countDown();
            }

            @Override
            public void onCompleted() {
                completed.countDown();
            }
        });

        // MockSttProvider finalises at 3 frames, MockTurnDetector at 5 — 5 exercises both, matching
        // the Python-side test of the same behaviour.
        for (int sequence = 0; sequence < 5; sequence++) {
            requestObserver.onNext(ClientMessage.newBuilder()
                    .setAudioFrame(AudioFrame.newBuilder()
                            .setSessionId(started.getSessionId())
                            .setPcm16(com.google.protobuf.ByteString.copyFrom(new byte[]{0, 0}))
                            .setSequence(sequence)
                            .build())
                    .build());
        }
        requestObserver.onNext(ClientMessage.newBuilder()
                .setSynthesize(SynthesizeText.newBuilder()
                        .setSessionId(started.getSessionId())
                        .setText("thank you, I have submitted your reading")
                        .build())
                .build());
        requestObserver.onCompleted();

        assertThat(completed.await(5, TimeUnit.SECONDS)).isTrue();

        assertThat(events).anySatisfy(event ->
                assertThat(event.hasFinalTranscript()).isTrue());
        assertThat(events.stream().filter(MediaEvent::hasFinalTranscript).findFirst().orElseThrow()
                .getFinalTranscript().getText()).isEqualTo("mock final transcript");
        assertThat(events).anySatisfy(event ->
                assertThat(event.hasTurnBoundary()).isTrue());
        assertThat(events.stream().filter(MediaEvent::hasAudioOut).count()).isEqualTo(3);

        blockingStub.endSession(EndSessionRequest.newBuilder()
                .setSessionId(started.getSessionId())
                .build());
    }

    private void waitUntilReady() throws IOException, InterruptedException {
        MediaRuntimeGrpc.MediaRuntimeBlockingStub probe = MediaRuntimeGrpc.newBlockingStub(channel);
        IllegalStateException lastFailure = null;
        for (int attempt = 0; attempt < 30; attempt++) {
            try {
                probe.startSession(StartSessionRequest.newBuilder()
                        .setCallId("readiness-probe")
                        .setTenantId("readiness-probe")
                        .build());
                return;
            } catch (Exception exception) {
                lastFailure = new IllegalStateException("Media runtime not ready yet", exception);
                Thread.sleep(100);
            }
        }
        throw lastFailure;
    }
}
