package com.holos.devtools;

import com.holos.qa.RubricCriterion;
import com.holos.qa.scoring.QaScoringPort;
import com.holos.qa.scoring.QaScoringProposal;
import com.holos.qa.scoring.QaScoringRequest;
import com.holos.qa.scoring.RawCriterionScore;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Deterministic, evidence-backed QA scores used only by the high-volume local demo profile. */
@Component
@Profile("demo-seed")
@ConditionalOnProperty(name = "agent.qa.scoring.provider", havingValue = "demo")
public class DemoQaScoringPort implements QaScoringPort {

    @Override
    public Optional<QaScoringProposal> score(QaScoringRequest request) {
        int evidence = request.transcript().getFirst().sequenceNumber();
        boolean escalated = request.transcript().stream()
                .anyMatch(line -> line.text().toLowerCase().contains("connecting you to a specialist"));
        Map<String, RawCriterionScore> scores = new LinkedHashMap<>();
        for (RubricCriterion criterion : request.criteria()) {
            int score = switch (criterion.key()) {
                case "greeting" -> criterion.maxScore();
                case "verification" -> escalated
                        ? Math.max(1, criterion.maxScore() - 3)
                        : Math.max(1, criterion.maxScore() - 1);
                case "resolution" -> escalated
                        ? Math.max(1, criterion.maxScore() - 2)
                        : criterion.maxScore();
                default -> Math.max(1, criterion.maxScore() - (escalated ? 2 : 1));
            };
            scores.put(criterion.key(), new RawCriterionScore(
                    Integer.toString(score), Integer.toString(evidence),
                    escalated ? "Escalation path needs reviewer attention." : "Expected call behavior is present."));
        }
        return Optional.of(new QaScoringProposal(scores));
    }

    @Override
    public String providerName() {
        return "demo";
    }
}
