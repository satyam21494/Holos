package com.holos.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.config.AgentProperties;
import com.holos.media.v1.JoinLiveKitRoomRequest;
import com.holos.media.v1.JoinLiveKitRoomResponse;
import com.holos.media.v1.LeaveLiveKitRoomRequest;
import com.holos.media.v1.LeaveLiveKitRoomResponse;
import com.holos.media.v1.MediaRuntimeGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real (in-process) gRPC server, not a mock of the generated stub — the same "test the
 * wire contract" discipline {@code MediaRuntimeRealtimeSessionClientTest} already established. */
class LiveKitMediaBridgeClientTest {

    private Server server;
    private ManagedChannel channel;
    private FakeServicer fakeServicer;
    private LiveKitMediaBridgeClient client;

    @BeforeEach
    void setUp() throws Exception {
        String serverName = "livekit-bridge-test-" + UUID.randomUUID();
        fakeServicer = new FakeServicer();
        server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(fakeServicer)
                .build()
                .start();
        channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();

        AgentProperties properties = new AgentProperties();
        properties.setPublicBaseUrl("http://holos-java:8080");
        properties.getSecurity().setServiceApiKey("service-key-abc");
        MarketSttTtsProviderSelector providerSelector = mock(MarketSttTtsProviderSelector.class);
        when(providerSelector.sttProviderFor("acme-tenant")).thenReturn("sarvam");
        when(providerSelector.ttsProviderFor("acme-tenant")).thenReturn("sarvam");
        client = new LiveKitMediaBridgeClient(properties, providerSelector, channel);
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void joinRoomSendsTheRoomNameThePublicBaseUrlAndTheMarketResolvedProviders() {
        client.joinRoom("sip-room-1", "acme-tenant");

        assertThat(fakeServicer.lastJoinRequest.get().getRoomName()).isEqualTo("sip-room-1");
        assertThat(fakeServicer.lastJoinRequest.get().getJavaBaseUrl()).isEqualTo("http://holos-java:8080");
        assertThat(fakeServicer.lastJoinRequest.get().getServiceApiKey()).isEqualTo("service-key-abc");
        assertThat(fakeServicer.lastJoinRequest.get().getSttProvider()).isEqualTo("sarvam");
        assertThat(fakeServicer.lastJoinRequest.get().getTtsProvider()).isEqualTo("sarvam");
    }

    @Test
    void leaveRoomSendsTheRoomName() {
        client.leaveRoom("sip-room-1");

        assertThat(fakeServicer.lastLeaveRequest.get().getRoomName()).isEqualTo("sip-room-1");
    }

    @Test
    void joinRoomDoesNotThrowWhenTheMediaRuntimeIsUnreachable() {
        channel.shutdownNow();

        client.joinRoom("sip-room-unreachable", "acme-tenant");
    }

    @Test
    void leaveRoomDoesNotThrowWhenTheMediaRuntimeIsUnreachable() {
        channel.shutdownNow();

        client.leaveRoom("sip-room-unreachable");
    }

    private static final class FakeServicer extends MediaRuntimeGrpc.MediaRuntimeImplBase {
        private final AtomicReference<JoinLiveKitRoomRequest> lastJoinRequest = new AtomicReference<>();
        private final AtomicReference<LeaveLiveKitRoomRequest> lastLeaveRequest = new AtomicReference<>();

        @Override
        public void joinLiveKitRoom(JoinLiveKitRoomRequest request, StreamObserver<JoinLiveKitRoomResponse> observer) {
            lastJoinRequest.set(request);
            observer.onNext(JoinLiveKitRoomResponse.newBuilder().setJoined(true).build());
            observer.onCompleted();
        }

        @Override
        public void leaveLiveKitRoom(LeaveLiveKitRoomRequest request, StreamObserver<LeaveLiveKitRoomResponse> observer) {
            lastLeaveRequest.set(request);
            observer.onNext(LeaveLiveKitRoomResponse.newBuilder().setLeft(true).build());
            observer.onCompleted();
        }
    }
}
