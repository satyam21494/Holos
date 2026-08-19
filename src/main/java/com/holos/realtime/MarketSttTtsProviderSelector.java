package com.holos.realtime;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.springframework.stereotype.Component;

/**
 * The one place a tenant's {@link MarketProfile} becomes a {@code media-runtime} provider-string
 * pair -- shared by {@link MediaRuntimeRealtimeSessionClient} (the {@code StreamAudio} path) and
 * {@link LiveKitMediaBridgeClient} (the LiveKit room-bridge path) so the same India/Global routing
 * decision is made once, not reimplemented per call site. Mirrors the exact shape
 * {@code MarketRoutedSmsProviderPort} already established for SMS: same tenant record, same port,
 * same code, routed by market.
 *
 * <p>{@link MarketProfile#INDIA} gets Sarvam for both STT and TTS (Saaras/Bulbul, purpose-built for
 * Indian languages and Indian-accented English -- see docs/holos-rebuild-plan.md's Stage 6 entry for
 * the research behind this choice). {@link MarketProfile#GLOBAL} gets Deepgram for STT (fastest
 * time-to-first-byte, tuned for standard English) and ElevenLabs for TTS (the standing benchmark for
 * natural English voice quality) -- a genuinely different pair per concern, not one vendor for both,
 * since neither Deepgram nor ElevenLabs is that vendor's own strongest offering for the other half.
 */
@Component
public class MarketSttTtsProviderSelector {

    private final TenantMarketProfileProvider marketProfileProvider;

    public MarketSttTtsProviderSelector(TenantMarketProfileProvider marketProfileProvider) {
        this.marketProfileProvider = marketProfileProvider;
    }

    public String sttProviderFor(String tenantId) {
        return switch (marketProfileProvider.marketProfileFor(tenantId)) {
            case INDIA -> "sarvam";
            case GLOBAL -> "deepgram";
        };
    }

    public String ttsProviderFor(String tenantId) {
        return switch (marketProfileProvider.marketProfileFor(tenantId)) {
            case INDIA -> "sarvam";
            case GLOBAL -> "elevenlabs";
        };
    }
}
