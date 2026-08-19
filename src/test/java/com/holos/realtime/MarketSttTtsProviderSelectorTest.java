package com.holos.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProperties;
import com.holos.tenant.market.TenantMarketProfileProvider;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MarketSttTtsProviderSelectorTest {

    @Test
    void anIndiaTenantGetsSarvamForBothSttAndTts() {
        MarketSttTtsProviderSelector selector = selectorFor(Map.of("torrent-power", MarketProfile.INDIA));

        assertThat(selector.sttProviderFor("torrent-power")).isEqualTo("sarvam");
        assertThat(selector.ttsProviderFor("torrent-power")).isEqualTo("sarvam");
    }

    @Test
    void aGlobalTenantGetsDeepgramForSttAndElevenLabsForTts() {
        MarketSttTtsProviderSelector selector = selectorFor(Map.of("acme-global", MarketProfile.GLOBAL));

        assertThat(selector.sttProviderFor("acme-global")).isEqualTo("deepgram");
        assertThat(selector.ttsProviderFor("acme-global")).isEqualTo("elevenlabs");
    }

    @Test
    void anUnconfiguredTenantDefaultsToIndiaAndTherforeSarvam() {
        MarketSttTtsProviderSelector selector = selectorFor(Map.of());

        assertThat(selector.sttProviderFor("never-configured-tenant")).isEqualTo("sarvam");
        assertThat(selector.ttsProviderFor("never-configured-tenant")).isEqualTo("sarvam");
    }

    private MarketSttTtsProviderSelector selectorFor(Map<String, MarketProfile> tenants) {
        TenantMarketProfileProperties properties = new TenantMarketProfileProperties();
        properties.setTenants(new java.util.LinkedHashMap<>(tenants));
        return new MarketSttTtsProviderSelector(new TenantMarketProfileProvider(properties));
    }
}
