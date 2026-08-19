package com.holos.knowledgebase;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default implementation: never generates an answer, so {@code GENERAL_SUPPORT} keeps returning its
 * existing canned string unless an operator explicitly configures a provider — the same
 * disabled-by-default rule every other model-backed port in this codebase follows
 * ({@code DisabledIntentInferencePort} is the exact precedent).
 */
@Component
@ConditionalOnProperty(
        name = "agent.knowledge-base.answer.provider",
        havingValue = "disabled",
        matchIfMissing = true
)
public class DisabledKnowledgeBaseAnswerPort implements KnowledgeBaseAnswerPort {

    @Override
    public Optional<String> answer(KnowledgeBaseAnswerRequest request) {
        return Optional.empty();
    }

    @Override
    public String providerName() {
        return "disabled";
    }
}
