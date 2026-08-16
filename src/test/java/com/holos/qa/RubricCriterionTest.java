package com.holos.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RubricCriterionTest {

    @Test
    void aWellFormedCriterionIsAccepted() {
        RubricCriterion criterion = new RubricCriterion("identity_verified", "Verified identity?", 2.0, 5);

        assertThat(criterion.weight()).isEqualTo(2.0);
        assertThat(criterion.maxScore()).isEqualTo(5);
    }

    @Test
    void aNonPositiveWeightIsRejected() {
        assertThatThrownBy(() -> new RubricCriterion("identity_verified", "Verified identity?", 0, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("weight must be positive");
    }

    @Test
    void aMaxScoreBelowOneIsRejected() {
        assertThatThrownBy(() -> new RubricCriterion("identity_verified", "Verified identity?", 1.0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxScore must be at least 1");
    }

    @Test
    void aBlankKeyIsRejected() {
        assertThatThrownBy(() -> new RubricCriterion("  ", "Label", 1.0, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be blank");
    }

    @Test
    void aBlankLabelIsRejected() {
        assertThatThrownBy(() -> new RubricCriterion("identity_verified", "  ", 1.0, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be blank");
    }
}
