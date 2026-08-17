package com.holos.qa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.qa.scoring.CriterionResult;
import com.holos.qa.scoring.QaScoringGateway;
import com.holos.qa.scoring.QaScoringResult;
import com.holos.qa.scoring.TranscriptLine;
import com.holos.sessions.CallTranscriptEntryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AI QA's own {@code CallCompleted} listener — the exact same shape
 * {@code PostCallAnalysisRunner} already established for post-call extraction, called directly
 * from {@code BankingVoiceAgentService.endSession()} rather than through a generic pub-sub
 * dispatch, since there is still exactly one kind of listener each of these events needs.
 *
 * <p>Most tenants have registered no rubric at all, and that is the common, cheap path: this
 * method loads the tenant's enabled rubrics first and returns immediately if there are none, never
 * touching the transcript store or the scoring gateway.
 *
 * <p>Deliberately synchronous, the same named, real limitation {@code PostCallAnalysisRunner}
 * already states for itself: {@link QaScoringGateway} is timeout-bounded so this cannot hang
 * forever, but a real (non-disabled) provider taking the full configured timeout still adds that
 * long to {@code endSession()} before it returns. Moving this off the call-teardown path is future
 * work, not attempted here.
 */
@Service
public class QaRunner {

    private static final Logger log = LoggerFactory.getLogger(QaRunner.class);

    private final QaRubricService rubricService;
    private final QaScoringGateway scoringGateway;
    private final CallTranscriptEntryRepository transcriptEntryRepository;
    private final QaResultRepository resultRepository;
    private final ObjectMapper objectMapper;

    public QaRunner(
            QaRubricService rubricService,
            QaScoringGateway scoringGateway,
            CallTranscriptEntryRepository transcriptEntryRepository,
            QaResultRepository resultRepository,
            ObjectMapper objectMapper
    ) {
        this.rubricService = rubricService;
        this.scoringGateway = scoringGateway;
        this.transcriptEntryRepository = transcriptEntryRepository;
        this.resultRepository = resultRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Scores every enabled, sampled-in rubric the tenant has registered against the given call's
     * transcript, storing one {@link QaResult} per rubric. Never throws — a failure evaluating one
     * rubric is logged and does not prevent the next rubric from running, the same "a provider that
     * throws must not take the call down with it" discipline {@code PostCallAnalysisRunner} already
     * applies to its own risky call.
     *
     * @param callDuration the just-ended call's total duration, for {@code minDurationSeconds}
     *                     sampling — supplied by the caller rather than looked up again, since
     *                     {@code BankingVoiceAgentService.endSession()} already has both
     *                     {@code startedAt} and {@code endedAt} in hand at the exact call site
     */
    public void runForCompletedCall(String tenantId, String sessionId, Duration callDuration) {
        List<QaRubric> rubrics = rubricService.listForTenant(tenantId).stream()
                .filter(QaRubric::isEnabled)
                .toList();
        if (rubrics.isEmpty()) {
            return;
        }

        Instant evaluatedAt = Instant.now();
        List<QaRubric> sampledRubrics = rubrics.stream()
                .filter(rubric -> isSampledIn(rubric, sessionId, callDuration, evaluatedAt))
                .toList();
        if (sampledRubrics.isEmpty()) {
            return;
        }

        List<TranscriptLine> transcript = loadTranscript(sessionId);
        for (QaRubric rubric : sampledRubrics) {
            try {
                evaluateOne(tenantId, sessionId, rubric, transcript);
            } catch (RuntimeException exception) {
                log.warn(
                        "AI QA scoring failed for session={} rubric={}",
                        sessionId, rubric.getName(), exception
                );
            }
        }
    }

    /**
     * A rubric with no sampling configured (all four fields null) always samples in — unchanged
     * behavior from before sampling existed. Otherwise every configured dimension must pass:
     * duration floor, effective window, and a deterministic rate bucket. "By agent" sampling is not
     * representable here at all — no call today records which {@code AgentVersion} ran it — and is
     * not silently approximated by anything else.
     *
     * <p>{@code sampleRatePercent} is deterministic, not a coin flip: a call is bucketed by hashing
     * its own session id (stable per the {@link String#hashCode()} contract), so the same call
     * always lands on the same side of the threshold — a config diff explains why a call was or
     * wasn't sampled, not a die roll a log line has to reconstruct after the fact, the same
     * reasoning {@code ShadowRunProperties} already applies to choosing an allowlist over a random
     * rollout percentage.
     */
    private boolean isSampledIn(QaRubric rubric, String sessionId, Duration callDuration, Instant evaluatedAt) {
        Integer minDurationSeconds = rubric.getMinDurationSeconds();
        if (minDurationSeconds != null && callDuration.toSeconds() < minDurationSeconds) {
            return false;
        }
        Instant effectiveFrom = rubric.getSamplingEffectiveFrom();
        if (effectiveFrom != null && evaluatedAt.isBefore(effectiveFrom)) {
            return false;
        }
        Instant effectiveUntil = rubric.getSamplingEffectiveUntil();
        if (effectiveUntil != null && evaluatedAt.isAfter(effectiveUntil)) {
            return false;
        }
        Integer sampleRatePercent = rubric.getSampleRatePercent();
        if (sampleRatePercent != null && sampleRatePercent < 100) {
            return Math.floorMod(sessionId.hashCode(), 100) < sampleRatePercent;
        }
        return true;
    }

    private void evaluateOne(String tenantId, String sessionId, QaRubric rubric, List<TranscriptLine> transcript) {
        List<RubricCriterion> criteria = rubricService.readCriteria(rubric);
        QaScoringResult result = scoringGateway.evaluate(criteria, transcript);
        BigDecimal overallScore = computeOverallScore(criteria, result);

        QaResult entity = new QaResult(
                tenantId, sessionId, rubric.getRubricId(), writeJson(result.criterionResults()), overallScore);
        resultRepository.save(entity);
    }

    /**
     * A weighted average across whichever criteria actually survived {@link QaScoringGateway}'s
     * validation, each first normalized to a 0–1 fraction of its own {@code maxScore} so criteria on
     * different scales (a 0–3 tone criterion next to a 0–5 resolution criterion) combine fairly
     * rather than one silently dominating because its scale happens to be larger. {@code null} when
     * nothing survived validation — there is nothing honest to average.
     */
    private BigDecimal computeOverallScore(List<RubricCriterion> criteria, QaScoringResult result) {
        double weightedSum = 0;
        double weightTotal = 0;
        for (RubricCriterion criterion : criteria) {
            CriterionResult criterionResult = result.criterionResults().get(criterion.key());
            if (criterionResult == null) {
                continue;
            }
            double fraction = (double) criterionResult.score() / criterion.maxScore();
            weightedSum += criterion.weight() * fraction;
            weightTotal += criterion.weight();
        }
        if (weightTotal == 0) {
            return null;
        }
        return BigDecimal.valueOf(weightedSum / weightTotal * 100.0).setScale(2, RoundingMode.HALF_UP);
    }

    private List<TranscriptLine> loadTranscript(String sessionId) {
        return transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId).stream()
                .map(entry -> new TranscriptLine(entry.getSequenceNumber(), entry.getSpeaker(), entry.getRedactedText()))
                .toList();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize AI QA scoring data.", exception);
        }
    }
}
