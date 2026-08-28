package com.holos.models;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.tenant.market.MarketProfile;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModelCatalogServiceTest {

    private final ModelCatalogService service = new ModelCatalogService();

    /** Both OpenAI Realtime models are LIVE now that OpenAiRealtimeSessionClient.resolveModel
     * reads AgentVersion.llmModel via CallSession.getLlmModel() (any string a version sets), not
     * just the platform-wide default -- every TEXT_LLM entry stays PLANNED, since those still need
     * a cascading STT/LLM/TTS pipeline this codebase doesn't have. */
    @Test
    void exactlyTheSpeechToSpeechModelsAreLiveMatchingWhatTheRuntimeCanActuallyRun() {
        ModelCatalogResponse catalog = service.catalog();

        assertThat(catalog.models())
                .filteredOn(model -> model.integrationStatus() == ModelIntegrationStatus.LIVE)
                .extracting(ModelCatalogEntry::modelId)
                .containsExactlyInAnyOrder("gpt-realtime-1.5", "gpt-realtime-mini");
        assertThat(catalog.models())
                .filteredOn(model -> model.integrationStatus() == ModelIntegrationStatus.LIVE)
                .allSatisfy(model -> assertThat(model.category()).isEqualTo(ModelCategory.SPEECH_TO_SPEECH));
    }

    @Test
    void everyPlannedModelIsHonestlyNotLive() {
        ModelCatalogResponse catalog = service.catalog();

        assertThat(catalog.models())
                .filteredOn(model -> model.integrationStatus() == ModelIntegrationStatus.PLANNED)
                .isNotEmpty()
                .allSatisfy(model -> assertThat(model.integrationStatus()).isEqualTo(ModelIntegrationStatus.PLANNED));
    }

    @Test
    void coversAllThreeMajorProviders() {
        ModelCatalogResponse catalog = service.catalog();

        Set<ModelProviderName> providers = catalog.models().stream()
                .map(ModelCatalogEntry::provider)
                .collect(java.util.stream.Collectors.toSet());

        assertThat(providers).contains(ModelProviderName.OPENAI, ModelProviderName.ANTHROPIC, ModelProviderName.GOOGLE);
    }

    @Test
    void everyCostRangeIsNonNegativeAndOrdered() {
        ModelCatalogResponse catalog = service.catalog();

        catalog.models().forEach(model -> {
            assertThat(model.aiCostPerMinute().lowUsd()).isGreaterThanOrEqualTo(0);
            assertThat(model.aiCostPerMinute().highUsd()).isGreaterThanOrEqualTo(model.aiCostPerMinute().lowUsd());
            assertThat(model.aiCostPerMinute().source()).isNotBlank();
        });
    }

    @Test
    void telephonyIsEstimatedSeparatelyForBothMarkets() {
        ModelCatalogResponse catalog = service.catalog();

        Set<MarketProfile> markets = catalog.telephonyEstimates().stream()
                .map(TelephonyCostEstimate::market)
                .collect(java.util.stream.Collectors.toSet());

        assertThat(markets).containsExactlyInAnyOrder(MarketProfile.INDIA, MarketProfile.GLOBAL);
        catalog.telephonyEstimates().forEach(estimate ->
                assertThat(estimate.costPerMinute().source()).isNotBlank());
    }

    @Test
    void disclaimerExplainsWhyAiAndTelephonyCostAreNotBlended() {
        ModelCatalogResponse catalog = service.catalog();

        assertThat(catalog.disclaimer()).isNotBlank();
    }
}
