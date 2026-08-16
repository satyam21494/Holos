package com.holos.qa;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class RubricValidatorTest {

    private final RubricValidator validator = new RubricValidator();

    @Test
    void aRubricWithNoCriteriaIsRejected() {
        assertThatThrownBy(() -> validator.validate(new ScoringRubric(List.of())))
                .isInstanceOf(RubricValidationException.class)
                .hasMessageContaining("at least one criterion");
    }

    @Test
    void duplicateCriterionKeysAreRejected() {
        ScoringRubric rubric = new ScoringRubric(List.of(
                new RubricCriterion("identity_verified", "Verified identity?", 1.0, 5),
                new RubricCriterion("identity_verified", "Verified identity again?", 2.0, 5)
        ));

        assertThatThrownBy(() -> validator.validate(rubric))
                .isInstanceOf(RubricValidationException.class)
                .hasMessageContaining("Duplicate criterion key: identity_verified");
    }

    @Test
    void aWellFormedMultiCriterionRubricPasses() {
        ScoringRubric rubric = new ScoringRubric(List.of(
                new RubricCriterion("identity_verified", "Verified identity?", 2.0, 5),
                new RubricCriterion("resolved_issue", "Resolved the issue?", 3.0, 5),
                new RubricCriterion("tone", "Professional tone?", 1.0, 5)
        ));

        assertThatCode(() -> validator.validate(rubric)).doesNotThrowAnyException();
    }
}
