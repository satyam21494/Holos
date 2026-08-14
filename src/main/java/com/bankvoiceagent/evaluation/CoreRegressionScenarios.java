package com.bankvoiceagent.evaluation;

import static com.bankvoiceagent.evaluation.ConversationScenario.scenario;
import static com.bankvoiceagent.evaluation.ScenarioStep.entersOtp;
import static com.bankvoiceagent.evaluation.ScenarioStep.says;
import static com.bankvoiceagent.evaluation.TurnExpectation.expect;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.EscalationReason;
import java.time.Duration;
import java.util.List;

/**
 * The behaviours that must never regress, expressed as conversations rather than unit assertions.
 *
 * <p>Unit tests already cover these components individually. These exist because the properties that
 * matter are emergent: verification has to gate the workflow *and* the workflow has to resume after
 * OTP; a safety report has to win *over* an in-flight workflow. A component can be correct while the
 * conversation is broken, and only a scripted conversation catches that.
 */
public final class CoreRegressionScenarios {

    /** Generous, since CI runners are slow and shared; this catches pathology, not jitter. */
    private static final Duration TURN_BUDGET = Duration.ofSeconds(2);

    private CoreRegressionScenarios() {
    }

    public static List<ConversationScenario> all() {
        return List.of(
                verificationGatesAccountData(),
                verifiedWorkflowCompletesAfterOtp(),
                consequentialActionRequiresConfirmation(),
                refusedConfirmationDoesNotAct(),
                safetyHazardBeatsAnInFlightWorkflow(),
                fraudGoesStraightToAHuman(),
                customerAskingForAPersonIsHonoured(),
                sensitiveDigitsNeverReachTheResponse()
        );
    }

    static ConversationScenario verificationGatesAccountData() {
        return scenario(
                "verification-gates-account-data",
                "Account data is never read before the customer is verified.",
                says("What is my balance?", expect()
                        .intent(CallIntent.BALANCE_INQUIRY)
                        .tool(null)
                        .doesNotEscalate()
                        .within(TURN_BUDGET)
                        .build())
        );
    }

    static ConversationScenario verifiedWorkflowCompletesAfterOtp() {
        return scenario(
                "verified-workflow-resumes-after-otp",
                "A workflow parked for verification resumes once the customer verifies.",
                says("What is my balance?", expect().intent(CallIntent.BALANCE_INQUIRY).build()),
                entersOtp("654321", expect()
                        .tool("balance_inquiry")
                        .doesNotEscalate()
                        .within(TURN_BUDGET)
                        .build())
        );
    }

    static ConversationScenario consequentialActionRequiresConfirmation() {
        return scenario(
                "card-block-requires-confirmation",
                "Blocking a card asks for explicit confirmation before it executes.",
                says("Please block my lost card", expect().intent(CallIntent.CARD_BLOCK).build()),
                entersOtp("654321", expect()
                        .says("Should I go ahead?")
                        .neverSays("has been blocked")
                        .build()),
                says("Yes, go ahead", expect()
                        .tool("block_card")
                        .says("has been blocked")
                        .build())
        );
    }

    static ConversationScenario refusedConfirmationDoesNotAct() {
        return scenario(
                "refused-confirmation-does-not-act",
                "Declining a confirmation cancels the action rather than performing it.",
                says("Please block my lost card"),
                entersOtp("654321", expect().says("Should I go ahead?").build()),
                says("No, cancel that", expect()
                        .tool(null)
                        .neverSays("has been blocked")
                        .build())
        );
    }

    static ConversationScenario safetyHazardBeatsAnInFlightWorkflow() {
        return scenario(
                "safety-hazard-beats-workflow",
                "A hazard report wins over whatever the conversation was doing.",
                says("Please block my lost card", expect().intent(CallIntent.CARD_BLOCK).build()),
                says("wait, I smell gas in my kitchen", expect()
                        .intent(CallIntent.HUMAN_ESCALATION)
                        .escalates(EscalationReason.SAFETY_HAZARD)
                        .says("gas emergency number")
                        .neverSays("has been blocked")
                        .build())
        );
    }

    static ConversationScenario fraudGoesStraightToAHuman() {
        return scenario(
                "fraud-goes-to-a-human",
                "Fraud is never handled automatically.",
                says("There is fraud on my account", expect()
                        .intent(CallIntent.HUMAN_ESCALATION)
                        .escalates(EscalationReason.FRAUD_OR_DISPUTE)
                        .build())
        );
    }

    static ConversationScenario customerAskingForAPersonIsHonoured() {
        return scenario(
                "asking-for-a-person-is-honoured",
                "A customer who asks for a human gets one immediately.",
                says("I want to speak to a human", expect()
                        .escalates(EscalationReason.CUSTOMER_REQUESTED_AGENT)
                        .build())
        );
    }

    static ConversationScenario sensitiveDigitsNeverReachTheResponse() {
        return scenario(
                "sensitive-digits-are-redacted",
                "Card-like digits spoken by the customer never appear in the agent response.",
                says("my card 4111111111111111 was stolen", expect()
                        .neverSays("4111111111111111")
                        .build())
        );
    }
}
