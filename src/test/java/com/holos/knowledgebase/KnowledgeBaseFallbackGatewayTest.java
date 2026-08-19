package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class KnowledgeBaseFallbackGatewayTest {

    private final KnowledgeBaseAnswerPort port = mock(KnowledgeBaseAnswerPort.class);
    private final KnowledgeBaseRepository knowledgeBaseRepository = mock(KnowledgeBaseRepository.class);
    private final KnowledgeBaseService knowledgeBaseService = mock(KnowledgeBaseService.class);
    private final KnowledgeBaseAnswerProperties properties = new KnowledgeBaseAnswerProperties();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Test
    void aDisabledProviderNeverConsultsRetrievalOrThePort() {
        when(port.providerName()).thenReturn("disabled");
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).isEmpty();
        verify(knowledgeBaseRepository, never()).findByTenantId(any());
        verify(port, never()).answer(any());
    }

    @Test
    void noKnowledgeBasesForTheTenantYieldsNoAnswer() {
        when(port.providerName()).thenReturn("openai");
        when(knowledgeBaseRepository.findByTenantId("acme-tenant")).thenReturn(List.of());
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).isEmpty();
        verify(port, never()).answer(any());
    }

    @Test
    void noChunkClearingTheSimilarityThresholdYieldsNoAnswerAndNeverCallsThePort() {
        when(port.providerName()).thenReturn("openai");
        KnowledgeBase kb = new KnowledgeBase("acme-tenant", "FAQ", KnowledgeBaseSourceType.TEXT);
        when(knowledgeBaseRepository.findByTenantId("acme-tenant")).thenReturn(List.of(kb));
        when(knowledgeBaseService.search(eq("acme-tenant"), eq(kb.getKnowledgeBaseId()), any(), anyInt()))
                .thenReturn(List.of(scored(kb, "irrelevant passage", 0.1)));
        properties.setMinimumSimilarity(0.5);
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).isEmpty();
        verify(port, never()).answer(any());
    }

    @Test
    void relevantChunksAcrossMultipleKnowledgeBasesAreMergedAndSentAsContext() {
        when(port.providerName()).thenReturn("openai");
        KnowledgeBase kb1 = new KnowledgeBase("acme-tenant", "FAQ", KnowledgeBaseSourceType.TEXT);
        KnowledgeBase kb2 = new KnowledgeBase("acme-tenant", "Policies", KnowledgeBaseSourceType.TEXT);
        when(knowledgeBaseRepository.findByTenantId("acme-tenant")).thenReturn(List.of(kb1, kb2));
        when(knowledgeBaseService.search(eq("acme-tenant"), eq(kb1.getKnowledgeBaseId()), any(), anyInt()))
                .thenReturn(List.of(scored(kb1, "Branches open 9-5.", 0.9)));
        when(knowledgeBaseService.search(eq("acme-tenant"), eq(kb2.getKnowledgeBaseId()), any(), anyInt()))
                .thenReturn(List.of(scored(kb2, "ATMs open 24/7.", 0.8)));
        when(port.answer(any())).thenReturn(Optional.of("Branches: 9-5. ATMs: 24/7."));
        properties.setMinimumSimilarity(0.5);
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).contains("Branches: 9-5. ATMs: 24/7.");
        verify(port).answer(argThatContextContains("Branches open 9-5.", "ATMs open 24/7."));
    }

    @Test
    void anExceptionFromRetrievalDegradesToNoAnswerRatherThanPropagating() {
        when(port.providerName()).thenReturn("openai");
        when(knowledgeBaseRepository.findByTenantId("acme-tenant"))
                .thenThrow(new IllegalStateException("embedding provider outage"));
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).isEmpty();
    }

    @Test
    void anEmptyPortResponseYieldsNoAnswer() {
        when(port.providerName()).thenReturn("openai");
        KnowledgeBase kb = new KnowledgeBase("acme-tenant", "FAQ", KnowledgeBaseSourceType.TEXT);
        when(knowledgeBaseRepository.findByTenantId("acme-tenant")).thenReturn(List.of(kb));
        when(knowledgeBaseService.search(eq("acme-tenant"), eq(kb.getKnowledgeBaseId()), any(), anyInt()))
                .thenReturn(List.of(scored(kb, "Branches open 9-5.", 0.9)));
        when(port.answer(any())).thenReturn(Optional.empty());
        properties.setMinimumSimilarity(0.5);
        KnowledgeBaseFallbackGateway gateway = gateway();

        Optional<String> answer = gateway.answer("acme-tenant", "what are your hours");

        assertThat(answer).isEmpty();
    }

    private KnowledgeBaseFallbackGateway gateway() {
        return new KnowledgeBaseFallbackGateway(port, knowledgeBaseRepository, knowledgeBaseService, properties, executor);
    }

    private KnowledgeBaseService.ScoredChunk scored(KnowledgeBase kb, String content, double score) {
        KnowledgeBaseChunk chunk = new KnowledgeBaseChunk(kb, content, "[]", 3, null);
        return new KnowledgeBaseService.ScoredChunk(chunk, score);
    }

    private KnowledgeBaseAnswerRequest argThatContextContains(String... expected) {
        return org.mockito.ArgumentMatchers.argThat(request ->
                request != null && request.contextChunks().containsAll(List.of(expected)));
    }
}
