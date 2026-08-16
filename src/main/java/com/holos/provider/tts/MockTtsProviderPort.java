package com.holos.provider.tts;

import com.holos.provider.ProviderBinding;
import com.holos.tenant.market.MarketProfile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default resolver, mirrors {@link com.holos.provider.stt.MockSttProviderPort}. */
@Component
@ConditionalOnProperty(name = "agent.provider.tts", havingValue = "mock", matchIfMissing = true)
public class MockTtsProviderPort implements TtsProviderPort {

    @Override
    public ProviderBinding resolve(String tenantId, MarketProfile market) {
        return ProviderBinding.of("mock");
    }
}
