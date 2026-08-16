package com.holos.postcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class AnalysisFieldTest {

    @Test
    void aBooleanFieldNeedsNoOptions() {
        AnalysisField field = new AnalysisField("offered_refund", "Did the agent offer a refund?",
                AnalysisFieldType.BOOLEAN, List.of());

        assertThat(field.options()).isEmpty();
    }

    @Test
    void aSelectorFieldRequiresAtLeastTwoOptions() {
        assertThatThrownBy(() -> new AnalysisField(
                "call_outcome", "Call outcome", AnalysisFieldType.SELECTOR, List.of("resolved")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least two options");
    }

    @Test
    void aNonSelectorFieldMayNotDeclareOptions() {
        assertThatThrownBy(() -> new AnalysisField(
                "hold_time_minutes", "Hold time in minutes", AnalysisFieldType.NUMBER, List.of("1", "2")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not declare options");
    }

    @Test
    void aBlankOptionIsRejected() {
        assertThatThrownBy(() -> new AnalysisField(
                "call_outcome", "Call outcome", AnalysisFieldType.SELECTOR, List.of("resolved", "   ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank option");
    }

    @Test
    void aBlankKeyIsRejected() {
        assertThatThrownBy(() -> new AnalysisField(
                "  ", "Label", AnalysisFieldType.TEXT, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be blank");
    }
}
