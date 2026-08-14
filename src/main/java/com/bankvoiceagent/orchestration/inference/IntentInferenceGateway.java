package com.bankvoiceagent.orchestration.inference;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.service.IntentDetection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * The only path by which a model may influence intent classification, and the place every safety
 * property is enforced.
 *
 * <p>The rules, all of which are covered by tests:
 * <ul>
 *   <li><b>Opt-in.</b> With the default {@code disabled} provider no model is ever consulted.</li>
 *   <li><b>Deterministic first.</b> The model is consulted only when keyword matching is genuinely
 *       weak, so a normal turn costs zero model calls.</li>
 *   <li><b>One call per turn.</b> There is no retry loop; a voice turn cannot afford one.</li>
 *   <li><b>Bounded input.</b> The utterance is already redacted, and is truncated to a configured
 *       length before it leaves the process.</li>
 *   <li><b>Hard timeout.</b> A slow provider is abandoned and the deterministic answer stands.</li>
 *   <li><b>Closed vocabulary.</b> A proposal naming anything outside the allowed intents is
 *       discarded, so a hallucinated intent cannot enter the pipeline.</li>
 *   <li><b>No privilege escalation.</b> Proposals for intents that route to money movement or
 *       account changes are refused outright — a model may never be the reason a privileged
 *       workflow is selected.</li>
 *   <li><b>Confidence ceiling.</b> Reported confidence is clamped so a confident-sounding proposal
 *       cannot outrank deterministic matching or clear the low-confidence escalation threshold.</li>
 *   <li><b>Fails safe.</b> Any exception degrades to the deterministic result.</li>
 * </ul>
 */
@Service
public class IntentInferenceGateway {

    private static final Logger log = LoggerFactory.getLogger(IntentInferenceGateway.class);

    /**
     * Intents a model proposal may never introduce. These select workflows that move money, block
     * instruments, or trigger fraud handling; they must come from deterministic matching or from the
     * customer confirming explicitly.
     */
    private static final Set<CallIntent> MODEL_INELIGIBLE_INTENTS = EnumSet.of(
            CallIntent.CARD_BLOCK,
            CallIntent.BILL_PAYMENT,
            CallIntent.FRAUD_REPORT
    );

    private final IntentInferencePort port;
    private final AgentProperties properties;
    private final ExecutorService executor;

    @Autowired
    public IntentInferenceGateway(IntentInferencePort port, AgentProperties properties) {
        this(port, properties, Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "intent-inference");
            thread.setDaemon(true);
            return thread;
        }));
    }

    IntentInferenceGateway(IntentInferencePort port, AgentProperties properties, ExecutorService executor) {
        this.port = port;
        this.properties = properties;
        this.executor = executor;
    }

    /**
     * Returns a refined detection, or the deterministic one unchanged. Never throws.
     */
    public IntentDetection refine(
            IntentDetection deterministic,
            String redactedUtterance,
            List<CallIntent> recentIntents,
            String language
    ) {
        AgentProperties.IntentInference config = properties.getOrchestration().getIntentInference();

        if ("disabled".equalsIgnoreCase(config.getProvider())) {
            return deterministic;
        }
        if (deterministic.confidence() >= config.getDeterministicConfidenceFloor()) {
            return deterministic;
        }

        Set<CallIntent> allowed = eligibleIntents();
        IntentInferenceRequest request = new IntentInferenceRequest(
                truncate(redactedUtterance, config.getMaxUtteranceCharacters()),
                allowed,
                recentIntents,
                language
        );

        Optional<IntentProposal> proposal = callWithinBudget(request, config);
        if (proposal.isEmpty()) {
            return deterministic;
        }

        IntentProposal candidate = proposal.get();
        if (candidate.intent() == null || !allowed.contains(candidate.intent())) {
            log.debug(
                    "Discarding out-of-vocabulary intent proposal from provider={}",
                    port.providerName()
            );
            return deterministic;
        }

        double clamped = Math.min(candidate.confidence(), config.getMaxProposalConfidence());
        if (clamped <= deterministic.confidence()) {
            return deterministic;
        }

        return new IntentDetection(
                candidate.intent(),
                clamped,
                "Model proposal via " + port.providerName() + ": " + safeRationale(candidate.rationale())
        );
    }

    private Optional<IntentProposal> callWithinBudget(
            IntentInferenceRequest request,
            AgentProperties.IntentInference config
    ) {
        Callable<Optional<IntentProposal>> task = () -> port.inferIntent(request);
        Future<Optional<IntentProposal>> future = executor.submit(task);
        try {
            return future.get(config.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return Optional.empty();
        } catch (Exception exception) {
            // Timeouts and provider failures are ordinary on a live call: degrade, never propagate.
            future.cancel(true);
            log.debug("Intent inference unavailable, falling back to deterministic classification.");
            return Optional.empty();
        }
    }

    private Set<CallIntent> eligibleIntents() {
        EnumSet<CallIntent> eligible = EnumSet.allOf(CallIntent.class);
        eligible.removeAll(MODEL_INELIGIBLE_INTENTS);
        return eligible;
    }

    private String truncate(String value, int maxCharacters) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxCharacters ? value : value.substring(0, maxCharacters);
    }

    private String safeRationale(String rationale) {
        if (rationale == null || rationale.isBlank()) {
            return "no rationale supplied";
        }
        String trimmed = rationale.strip();
        return trimmed.length() <= 160 ? trimmed : trimmed.substring(0, 160);
    }
}
