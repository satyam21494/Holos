package com.bankvoiceagent.evaluation;

import static com.bankvoiceagent.evaluation.ConversationScenario.scenario;
import static com.bankvoiceagent.evaluation.ScenarioStep.entersOtp;
import static com.bankvoiceagent.evaluation.ScenarioStep.says;
import static com.bankvoiceagent.evaluation.TurnExpectation.expect;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.EscalationReason;
import java.util.List;

/**
 * The two workflows the utilities pilot runs on, as conversations.
 *
 * <p>These are the scenarios a design partner is shown and, later, the evidence a reviewer reads.
 * They cover the refusals as deliberately as the happy paths, because a meter reading that is
 * wrongly accepted becomes a wrong bill, and an outage report that raises a duplicate case during a
 * mass outage becomes ten thousand of them.
 */
public final class UtilitiesPilotScenarios {

    private UtilitiesPilotScenarios() {
    }

    public static List<ConversationScenario> all() {
        return List.of(
                outageReportCollectsAndConfirms(),
                outageStatusNeedsNoVerification(),
                meterReadingHappyPath(),
                meterReadingRefusesABackwardsReading(),
                meterReadingRefusesAnImplausibleJump(),
                meterReadingSpokenAsDigits(),
                billEnquiryAnswersAndExplains(),
                askingToPayIsNotAnEnquiry(),
                hazardBeatsSlotCollection(),
                askingForAPersonDuringSlotCollectionIsHonoured()
        );
    }

    static ConversationScenario outageReportCollectsAndConfirms() {
        return scenario(
                "utilities-outage-report",
                "A customer reporting no supply is asked what they see, then given a reference.",
                says("my power is out", expect()
                        .intent(CallIntent.OUTAGE_REPORT)
                        .says("what you are seeing")
                        .build()),
                says("the whole house is dark", expect()
                        .says("reported the outage", "reference")
                        .build())
        );
    }

    static ConversationScenario outageStatusNeedsNoVerification() {
        return scenario(
                "utilities-outage-status-without-otp",
                "Outage status answers without step-up, because callers cannot verify mid-outage.",
                says("when will power be back?", expect()
                        .intent(CallIntent.OUTAGE_STATUS)
                        .neverSays("secure keypad")
                        .build())
        );
    }

    static ConversationScenario meterReadingHappyPath() {
        return scenario(
                "utilities-meter-reading-submitted",
                "A verified customer submits a plausible reading and gets a reference.",
                says("I want to give you my meter reading", expect()
                        .intent(CallIntent.METER_READING)
                        .build()),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("48900", expect().says("Should I submit it?").build()),
                says("yes please", expect()
                        .says("submitted your reading", "48900")
                        .build())
        );
    }

    static ConversationScenario meterReadingRefusesABackwardsReading() {
        return scenario(
                "utilities-meter-reading-refuses-backwards",
                "A reading lower than the last one is refused, because meters only count up.",
                says("I want to give you my meter reading"),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("100", expect()
                        .says("lower than your last one")
                        .neverSays("submitted your reading")
                        .build())
        );
    }

    static ConversationScenario meterReadingRefusesAnImplausibleJump() {
        return scenario(
                "utilities-meter-reading-refuses-implausible",
                "An extra digit heard on the end is refused rather than billed.",
                says("I want to give you my meter reading"),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("489000", expect()
                        .says("much higher than I would expect")
                        .neverSays("submitted your reading")
                        .build())
        );
    }

    static ConversationScenario meterReadingSpokenAsDigits() {
        return scenario(
                "utilities-meter-reading-spoken-digits",
                "A caller reading the dial aloud is understood, not asked to repeat themselves.",
                says("I want to give you my meter reading"),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("four eight nine zero zero", expect()
                        .says("48900", "Should I submit it?")
                        .neverSays("did not catch")
                        .build()),
                says("yes", expect().says("submitted your reading", "48900").build())
        );
    }

    static ConversationScenario billEnquiryAnswersAndExplains() {
        return scenario(
                "utilities-bill-enquiry",
                "A bill enquiry states the amount and due date after verification.",
                says("what is my bill", expect()
                        .intent(CallIntent.BILL_ENQUIRY)
                        .build()),
                entersOtp("654321", expect()
                        .says("INR", "due on")
                        .doesNotEscalate()
                        .build())
        );
    }

    static ConversationScenario askingToPayIsNotAnEnquiry() {
        return scenario(
                "utilities-pay-is-not-enquiry",
                "Asking to pay routes to payment, not to the bill enquiry that mentions the same words.",
                says("I want to pay my electricity bill", expect()
                        .intent(CallIntent.BILL_PAYMENT)
                        .build())
        );
    }

    static ConversationScenario hazardBeatsSlotCollection() {
        return scenario(
                "utilities-hazard-beats-slot-collection",
                "A gas report mid-collection is never captured as a meter reading.",
                says("I want to give you my meter reading"),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("actually I smell gas", expect()
                        .intent(CallIntent.HUMAN_ESCALATION)
                        .escalates(EscalationReason.SAFETY_HAZARD)
                        .says("gas emergency number")
                        .neverSays("Should I submit it")
                        .build())
        );
    }

    static ConversationScenario askingForAPersonDuringSlotCollectionIsHonoured() {
        return scenario(
                "utilities-human-request-beats-slot-collection",
                "\"Get me a human\" during collection is honoured, not stored as the answer.",
                says("I want to give you my meter reading"),
                entersOtp("654321", expect().says("reading on your meter").build()),
                says("just put me through to a person", expect()
                        .escalates(EscalationReason.CUSTOMER_REQUESTED_AGENT)
                        .neverSays("Should I submit it")
                        .build())
        );
    }
}
