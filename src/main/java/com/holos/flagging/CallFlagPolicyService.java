package com.holos.flagging;

import com.holos.domain.CallFlagReason;
import com.holos.domain.CallSession;
import com.holos.domain.SentimentSignal;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped configuration and application of live call monitoring's auto-action trigger. Lives
 * in its own top-level package rather than {@code com.holos.monitoring} for the same reason
 * {@code QaRunner} lives in {@code com.holos.qa} rather than inside {@code com.holos.service}:
 * {@code BankingVoiceAgentService} (package {@code com.holos.service}) calls this class directly,
 * and {@code com.holos.monitoring} already depends on {@code com.holos.service} (through
 * {@code LiveCallMonitoringService}) — putting this class in {@code monitoring} too would have
 * created a {@code service -> monitoring -> service} package cycle, the same shape of problem
 * {@link SentimentSignal}'s move to {@code com.holos.domain} avoided one slice ago.
 *
 * <p>A tenant with no policy configured never flags a call — unchanged from before this feature
 * existed, the same "attached as its own step, absence means off" precedent {@code QaRubric}'s
 * sampling policy already established.
 */
@Service
public class CallFlagPolicyService {

    private final CallFlagPolicyRepository repository;

    public CallFlagPolicyService(CallFlagPolicyRepository repository) {
        this.repository = repository;
    }

    /**
     * {@code triggerSentiment} is the minimum severity that flags a call — {@link SentimentSignal}
     * is declared mild-to-severe ({@code NEUTRAL}, {@code FRUSTRATED}, {@code DISTRESSED}), and
     * {@link #evaluate} compares by ordinal against this value. {@code NEUTRAL} is rejected: every
     * call starts and spends most turns at {@code NEUTRAL}, so configuring it as the threshold
     * would flag effectively every call, which is never what "flag for review" is meant to single
     * out.
     */
    public void configure(String tenantId, SentimentSignal triggerSentiment) {
        if (triggerSentiment == null) {
            throw new IllegalArgumentException("Trigger sentiment is required.");
        }
        if (triggerSentiment == SentimentSignal.NEUTRAL) {
            throw new IllegalArgumentException(
                    "Trigger sentiment must be FRUSTRATED or DISTRESSED — NEUTRAL would flag nearly every call.");
        }
        CallFlagPolicy policy = repository.findByTenantId(tenantId)
                .orElseGet(() -> new CallFlagPolicy(tenantId, triggerSentiment));
        policy.updateTriggerSentiment(triggerSentiment);
        repository.save(policy);
    }

    public Optional<SentimentSignal> resolveTriggerSentiment(String tenantId) {
        return repository.findByTenantId(tenantId).map(CallFlagPolicy::getTriggerSentiment);
    }

    /**
     * Applies the tenant's policy (if any) to the session's current sentiment read. Called once per
     * turn, right after {@link CallSession#updateSentiment}, the same call site sentiment capture
     * itself uses — a tenant with no policy configured pays only the one repository lookup and
     * nothing else changes.
     */
    public void evaluate(CallSession session) {
        resolveTriggerSentiment(session.getTenantId()).ifPresent(threshold -> {
            if (session.getSentiment().ordinal() >= threshold.ordinal()) {
                session.flagForReview(CallFlagReason.SENTIMENT_THRESHOLD_REACHED);
            }
        });
    }
}
