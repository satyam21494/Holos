package com.holos.provider.stt;

import com.holos.provider.ProviderBinding;
import com.holos.tenant.market.MarketProfile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default resolver: always resolves to the mock STT provider regardless of market, matching every
 * other mock in this codebase — safe to run with nothing configured. Real India/Global resolution
 * (Sarvam vs Deepgram) is Stage 1 work, wired here once the media-runtime split lands.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.stt", havingValue = "mock", matchIfMissing = true)
public class MockSttProviderPort implements SttProviderPort {

    @Override
    public ProviderBinding resolve(String tenantId, MarketProfile market) {
        return ProviderBinding.of("mock");
    }
}
