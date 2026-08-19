package com.holos.knowledgebase;

import java.util.Optional;

/**
 * Provider boundary for generating a free-text answer grounded in retrieved knowledge base
 * content — the "LLM-fallback path" {@code docs/holos-rebuild-plan.md} names, reached only for
 * {@code CallIntent.GENERAL_SUPPORT} (see {@code BankingVoiceAgentService.responseFor}), never a
 * privileged intent.
 *
 * <p>Same contract shape as {@code IntentInferencePort}/{@code PostCallExtractionPort}:
 * implementations must not throw for provider failures, timeouts, or malformed responses — those
 * degrade to {@link Optional#empty()}, which {@link KnowledgeBaseFallbackGateway} treats as "no
 * generated answer, use the existing canned fallback text instead."
 */
public interface KnowledgeBaseAnswerPort {

    Optional<String> answer(KnowledgeBaseAnswerRequest request);

    /** Short provider name, for logging/diagnostics only. */
    String providerName();
}
