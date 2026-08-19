package com.holos.knowledgebase;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * The only path by which a knowledge-base-grounded answer may reach a customer — the same role
 * {@code IntentInferenceGateway}/{@code PostCallExtractionGateway} play for their own model calls,
 * applied to {@code CallIntent.GENERAL_SUPPORT}'s canned fallback text (see
 * {@code BankingVoiceAgentService.responseFor}).
 *
 * <p>The rules, the same shape as the other two gateways:
 * <ul>
 *   <li><b>Opt-in.</b> With the default {@code disabled} provider, no model is ever consulted and
 *       the existing canned {@code GENERAL_SUPPORT} text stands unchanged.</li>
 *   <li><b>Retrieval first, always.</b> {@link KnowledgeBaseAnswerPort} is never called unless real
 *       retrieval found at least one chunk above {@code minimum-similarity} — an LLM call with no
 *       relevant context to ground it is strictly worse than the existing canned text, not just
 *       unnecessary spend.</li>
 *   <li><b>Tenant-scoped, always.</b> Every tenant's own knowledge bases only, via
 *       {@link KnowledgeBaseRepository#findByTenantId} — the same tenant-isolation discipline
 *       {@link KnowledgeBaseService} itself already enforces.</li>
 *   <li><b>One call per turn.</b> No retry loop — a voice turn cannot afford one.</li>
 *   <li><b>Bounded input.</b> The utterance is truncated before it leaves the process.</li>
 *   <li><b>Hard timeout.</b> A slow provider is abandoned and the canned text stands.</li>
 *   <li><b>Fails safe.</b> Any exception, including one from retrieval itself (a real embedding
 *       provider outage), degrades to {@link Optional#empty()} — never propagates into a live
 *       call.</li>
 * </ul>
 */
@Service
@EnableConfigurationProperties(KnowledgeBaseAnswerProperties.class)
public class KnowledgeBaseFallbackGateway {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseFallbackGateway.class);

    private final KnowledgeBaseAnswerPort port;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeBaseAnswerProperties properties;
    private final ExecutorService executor;

    @Autowired
    public KnowledgeBaseFallbackGateway(
            KnowledgeBaseAnswerPort port,
            KnowledgeBaseRepository knowledgeBaseRepository,
            KnowledgeBaseService knowledgeBaseService,
            KnowledgeBaseAnswerProperties properties
    ) {
        this(port, knowledgeBaseRepository, knowledgeBaseService, properties, Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "knowledge-base-answer");
            thread.setDaemon(true);
            return thread;
        }));
    }

    KnowledgeBaseFallbackGateway(
            KnowledgeBaseAnswerPort port,
            KnowledgeBaseRepository knowledgeBaseRepository,
            KnowledgeBaseService knowledgeBaseService,
            KnowledgeBaseAnswerProperties properties,
            ExecutorService executor
    ) {
        this.port = port;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.knowledgeBaseService = knowledgeBaseService;
        this.properties = properties;
        this.executor = executor;
    }

    /** Returns a generated answer, or {@link Optional#empty()} when nothing here applies -- the
     * caller falls back to its own existing canned text in that case, exactly as before this
     * gateway existed. Never throws. */
    public Optional<String> answer(String tenantId, String redactedUtterance) {
        if (!isRealProvider()) {
            return Optional.empty();
        }

        try {
            List<String> context = retrieveContext(tenantId, redactedUtterance);
            if (context.isEmpty()) {
                return Optional.empty();
            }

            String question = truncate(redactedUtterance, properties.getMaxQuestionCharacters());
            return callWithinBudget(new KnowledgeBaseAnswerRequest(question, context));
        } catch (RuntimeException exception) {
            log.debug("Knowledge base fallback unavailable for tenant={}", tenantId, exception);
            return Optional.empty();
        }
    }

    private boolean isRealProvider() {
        return !"disabled".equalsIgnoreCase(port.providerName());
    }

    private List<String> retrieveContext(String tenantId, String utterance) {
        return knowledgeBaseRepository.findByTenantId(tenantId).stream()
                .flatMap(kb -> knowledgeBaseService
                        .search(tenantId, kb.getKnowledgeBaseId(), utterance, properties.getTopK())
                        .stream())
                .filter(scored -> scored.score() >= properties.getMinimumSimilarity())
                .sorted(Comparator.comparingDouble(KnowledgeBaseService.ScoredChunk::score).reversed())
                .limit(properties.getTopK())
                .map(scored -> scored.chunk().getContent())
                .toList();
    }

    private Optional<String> callWithinBudget(KnowledgeBaseAnswerRequest request) {
        Callable<Optional<String>> task = () -> port.answer(request);
        Future<Optional<String>> future = executor.submit(task);
        try {
            return future.get(properties.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return Optional.empty();
        } catch (Exception exception) {
            // Timeouts and provider failures are ordinary on a live call: degrade, never propagate.
            future.cancel(true);
            log.debug("Knowledge base answer unavailable, falling back to canned text.");
            return Optional.empty();
        }
    }

    private String truncate(String value, int maxCharacters) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxCharacters ? value : value.substring(0, maxCharacters);
    }
}
