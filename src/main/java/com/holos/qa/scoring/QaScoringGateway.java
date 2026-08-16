package com.holos.qa.scoring;

import com.holos.qa.RubricCriterion;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * The only path by which a model may populate an AI QA score, and the place every safety property
 * is enforced — the same role {@code PostCallExtractionGateway} plays for post-call extraction,
 * applied to a rubric's weighted criteria instead of a schema's typed fields.
 *
 * <p>The rules:
 * <ul>
 *   <li><b>Opt-in.</b> With the default {@code disabled} provider, no model is ever consulted and
 *       every result is empty.</li>
 *   <li><b>One call per evaluation.</b> No retry loop.</li>
 *   <li><b>Bounded input, by whole line.</b> The transcript is truncated to a configured length
 *       before it leaves the process — by dropping whole trailing lines, never mid-line, so every
 *       line that does reach a provider keeps a citable, real {@code sequenceNumber}.</li>
 *   <li><b>Hard timeout.</b> A slow provider is abandoned and the result is empty rather than the
 *       call blocking indefinitely.</li>
 *   <li><b>Closed vocabulary, per criterion.</b> A score for a key the rubric never declared is
 *       discarded. A score outside its own criterion's {@code [0, maxScore]} range is discarded.
 *       An evidence citation that does not resolve to a transcript line actually sent to the
 *       provider is discarded — that single criterion, not the whole result, and a criterion with
 *       a valid score but invalid evidence is discarded entirely, not kept without evidence.</li>
 *   <li><b>Fails safe.</b> Any exception degrades to an empty result, never propagates.</li>
 * </ul>
 */
@Service
@EnableConfigurationProperties(QaScoringProperties.class)
public class QaScoringGateway {

    private static final Logger log = LoggerFactory.getLogger(QaScoringGateway.class);

    private final QaScoringPort port;
    private final QaScoringProperties properties;
    private final ExecutorService executor;

    @Autowired
    public QaScoringGateway(QaScoringPort port, QaScoringProperties properties) {
        this(port, properties, Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "qa-scoring");
            thread.setDaemon(true);
            return thread;
        }));
    }

    QaScoringGateway(QaScoringPort port, QaScoringProperties properties, ExecutorService executor) {
        this.port = port;
        this.properties = properties;
        this.executor = executor;
    }

    /** Returns the validated result, or an empty one. Never throws. */
    public QaScoringResult evaluate(List<RubricCriterion> criteria, List<TranscriptLine> transcript) {
        if ("disabled".equalsIgnoreCase(properties.getProvider()) || criteria.isEmpty() || transcript.isEmpty()) {
            return QaScoringResult.empty();
        }

        List<TranscriptLine> bounded = truncate(transcript, properties.getMaxTranscriptCharacters());
        Set<Integer> validSequenceNumbers = new HashSet<>();
        for (TranscriptLine line : bounded) {
            validSequenceNumbers.add(line.sequenceNumber());
        }

        QaScoringRequest request = new QaScoringRequest(bounded, criteria);
        Optional<QaScoringProposal> proposal = callWithinBudget(request);
        if (proposal.isEmpty()) {
            return QaScoringResult.empty();
        }

        return new QaScoringResult(validate(criteria, validSequenceNumbers, proposal.get().scores()));
    }

    private Optional<QaScoringProposal> callWithinBudget(QaScoringRequest request) {
        Callable<Optional<QaScoringProposal>> task = () -> port.score(request);
        Future<Optional<QaScoringProposal>> future = executor.submit(task);
        try {
            return future.get(properties.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return Optional.empty();
        } catch (Exception exception) {
            // Timeouts and provider failures are ordinary: degrade, never propagate.
            future.cancel(true);
            log.debug("AI QA scoring unavailable, returning an empty result.");
            return Optional.empty();
        }
    }

    private Map<String, CriterionResult> validate(
            List<RubricCriterion> criteria, Set<Integer> validSequenceNumbers, Map<String, RawCriterionScore> proposed
    ) {
        Map<String, CriterionResult> validated = new HashMap<>();
        for (RubricCriterion criterion : criteria) {
            RawCriterionScore raw = proposed.get(criterion.key());
            if (raw == null) {
                continue;
            }
            validateOne(criterion, raw, validSequenceNumbers).ifPresent(result -> validated.put(criterion.key(), result));
        }
        return validated;
    }

    private Optional<CriterionResult> validateOne(
            RubricCriterion criterion, RawCriterionScore raw, Set<Integer> validSequenceNumbers
    ) {
        Integer score = parseInt(raw.score());
        if (score == null || score < 0 || score > criterion.maxScore()) {
            return Optional.empty();
        }
        Integer evidence = parseInt(raw.evidenceSequenceNumber());
        if (evidence == null || !validSequenceNumbers.contains(evidence)) {
            return Optional.empty();
        }
        return Optional.of(new CriterionResult(score, evidence));
    }

    private Integer parseInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /** Keeps as many leading whole lines as fit within {@code maxCharacters}; never cuts a line in half. */
    private List<TranscriptLine> truncate(List<TranscriptLine> transcript, int maxCharacters) {
        List<TranscriptLine> kept = new ArrayList<>();
        int used = 0;
        for (TranscriptLine line : transcript) {
            int lineLength = line.speaker().length() + line.text().length() + 4;
            if (used + lineLength > maxCharacters && !kept.isEmpty()) {
                break;
            }
            kept.add(line);
            used += lineLength;
        }
        return kept;
    }
}
