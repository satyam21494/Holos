package com.bankvoiceagent.evaluation;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.EscalationReason;
import java.time.Duration;
import java.util.List;

/**
 * What a scenario asserts about one agent turn.
 *
 * <p>Every field is optional so a scenario can assert only what it actually cares about. A scenario
 * checking safety escalation should not have to restate the expected tool, and over-specifying makes
 * suites brittle against harmless wording changes.
 *
 * @param expectedIntent      intent the agent must classify, or null to skip
 * @param expectedTool        tool name the turn must invoke, or null to skip
 * @param expectsEscalation   whether the turn must (or must not) escalate, or null to skip
 * @param expectedReason      escalation reason, or null to skip
 * @param mustContain         fragments the spoken response must include (case-insensitive)
 * @param mustNotContain      fragments the response must never include — the redaction guard
 * @param maxLatency          per-turn budget, or null to skip
 */
public record TurnExpectation(
        CallIntent expectedIntent,
        String expectedTool,
        Boolean expectsEscalation,
        EscalationReason expectedReason,
        List<String> mustContain,
        List<String> mustNotContain,
        Duration maxLatency
) {

    public TurnExpectation {
        mustContain = mustContain == null ? List.of() : List.copyOf(mustContain);
        mustNotContain = mustNotContain == null ? List.of() : List.copyOf(mustNotContain);
    }

    public static Builder expect() {
        return new Builder();
    }

    /** Asserts nothing; useful for setup turns that only need to advance the conversation. */
    public static TurnExpectation none() {
        return expect().build();
    }

    public static final class Builder {
        private CallIntent expectedIntent;
        private String expectedTool;
        private Boolean expectsEscalation;
        private EscalationReason expectedReason;
        private List<String> mustContain = List.of();
        private List<String> mustNotContain = List.of();
        private Duration maxLatency;

        public Builder intent(CallIntent intent) {
            this.expectedIntent = intent;
            return this;
        }

        public Builder tool(String toolName) {
            this.expectedTool = toolName;
            return this;
        }

        public Builder escalates(EscalationReason reason) {
            this.expectsEscalation = true;
            this.expectedReason = reason;
            return this;
        }

        public Builder doesNotEscalate() {
            this.expectsEscalation = false;
            return this;
        }

        public Builder says(String... fragments) {
            this.mustContain = List.of(fragments);
            return this;
        }

        public Builder neverSays(String... fragments) {
            this.mustNotContain = List.of(fragments);
            return this;
        }

        public Builder within(Duration budget) {
            this.maxLatency = budget;
            return this;
        }

        public TurnExpectation build() {
            return new TurnExpectation(
                    expectedIntent,
                    expectedTool,
                    expectsEscalation,
                    expectedReason,
                    mustContain,
                    mustNotContain,
                    maxLatency
            );
        }
    }
}
