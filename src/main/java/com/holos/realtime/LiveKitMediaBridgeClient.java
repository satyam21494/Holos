package com.holos.realtime;

import com.holos.config.AgentProperties;
import com.holos.media.v1.JoinLiveKitRoomRequest;
import com.holos.media.v1.LeaveLiveKitRoomRequest;
import com.holos.media.v1.MediaRuntimeGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Tells the media runtime to join or leave a LiveKit room on Java's behalf — see
 * {@code proto/media.proto}'s {@code JoinLiveKitRoom}/{@code LeaveLiveKitRoom} javadoc for why this
 * exists: LiveKit's Java SDK is control-plane only (rooms, tokens, webhooks), not an audio-capable
 * RTC client, so the control plane cannot capture a LiveKit caller's audio itself the way it reads a
 * Twilio/Exotel WebSocket. The media runtime becomes the room participant instead, and calls back
 * into this app's own {@code POST /api/v1/ai/sessions/{sessionId}/turns} for each finished caller
 * turn — the same synchronous text-in/text-out seat Stage 7's chat channel already uses.
 *
 * <p>Deliberately a separate small component from {@link MediaRuntimeRealtimeSessionClient} rather
 * than folded into it: this is one-shot room lifecycle control (join once, leave once), not a
 * {@link RealtimeSessionClient} implementation — no audio or text ever flows through this class.
 * Shares the same {@code agent.realtime.media-runtime-host}/{@code -port} target, since it is
 * genuinely the same media-runtime process, just a different RPC on the same service.
 */
@Component
@ConditionalOnProperty(prefix = "agent.livekit", name = "enabled", havingValue = "true")
public class LiveKitMediaBridgeClient {

    private static final Logger log = LoggerFactory.getLogger(LiveKitMediaBridgeClient.class);

    private final AgentProperties properties;
    private final MarketSttTtsProviderSelector providerSelector;
    private final ManagedChannel channel;
    private final MediaRuntimeGrpc.MediaRuntimeBlockingStub blockingStub;

    @Autowired
    public LiveKitMediaBridgeClient(AgentProperties properties, MarketSttTtsProviderSelector providerSelector) {
        this(
                properties,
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
    LiveKitMediaBridgeClient(
            AgentProperties properties, MarketSttTtsProviderSelector providerSelector, ManagedChannel channel
    ) {
        this.properties = properties;
        this.providerSelector = providerSelector;
        this.channel = channel;
        this.blockingStub = MediaRuntimeGrpc.newBlockingStub(channel);
    }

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

    /** Never throws — a failed join must not take the inbound webhook down with it; the call
     * degrades to a session that started but has no media flowing, the same honest failure shape a
     * Twilio/Exotel call has if its own WebSocket never connects. Logged, not swallowed silently.
     *
     * <p>{@code tenantId} drives {@link MarketSttTtsProviderSelector} the same way it does for
     * {@link MediaRuntimeRealtimeSessionClient}'s own {@code StreamAudio} path. Today every LiveKit
     * session is started under {@code CallSession.DEFAULT_TENANT_ID} (see
     * {@code LiveKitWebhookController}'s own javadoc on why real per-tenant call routing for a
     * LiveKit-originated call does not exist yet), so this resolves whichever market that tenant is
     * configured under -- not yet a real dialed-number-style routing decision. */
    public void joinRoom(String roomName, String tenantId) {
        try {
            blockingStub.joinLiveKitRoom(JoinLiveKitRoomRequest.newBuilder()
                    .setRoomName(roomName)
                    .setJavaBaseUrl(properties.getPublicBaseUrl())
                    .setServiceApiKey(properties.getSecurity().getServiceApiKey())
                    .setSttProvider(providerSelector.sttProviderFor(tenantId))
                    .setTtsProvider(providerSelector.ttsProviderFor(tenantId))
                    .build());
        } catch (StatusRuntimeException exception) {
            log.error("Failed to join LiveKit room {} on the media runtime", roomName, exception);
        }
    }

    /** Same never-throws reasoning as {@link #joinRoom} — call teardown must proceed even if the
     * media runtime is unreachable. */
    public void leaveRoom(String roomName) {
        try {
            blockingStub.leaveLiveKitRoom(LeaveLiveKitRoomRequest.newBuilder()
                    .setRoomName(roomName)
                    .build());
        } catch (StatusRuntimeException exception) {
            log.warn("Failed to leave LiveKit room {} on the media runtime", roomName, exception);
        }
    }
}
