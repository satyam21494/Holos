package com.bankvoiceagent.evaluation;

import java.util.Objects;

/**
 * One step of a scripted conversation: something the customer does, and what must be true after.
 *
 * <p>{@link Kind} exists because a realistic conversation is not only utterances — verification and
 * barge-in change agent behaviour and have to be scriptable, or scenarios can only ever cover the
 * happy path.
 */
public record ScenarioStep(Kind kind, String input, TurnExpectation expectation) {

    public enum Kind {
        /** The customer says something. */
        UTTERANCE,
        /** The customer enters an OTP on the secure keypad. */
        SECURE_OTP,
        /** The customer supplies a voice biometric assertion. */
        VOICE_BIOMETRIC
    }

    public ScenarioStep {
        Objects.requireNonNull(kind, "kind");
        expectation = expectation == null ? TurnExpectation.none() : expectation;
    }

    public static ScenarioStep says(String utterance, TurnExpectation expectation) {
        return new ScenarioStep(Kind.UTTERANCE, utterance, expectation);
    }

    public static ScenarioStep says(String utterance) {
        return says(utterance, TurnExpectation.none());
    }

    public static ScenarioStep entersOtp(String otpCode, TurnExpectation expectation) {
        return new ScenarioStep(Kind.SECURE_OTP, otpCode, expectation);
    }

    public static ScenarioStep suppliesBiometric(String assertionToken, TurnExpectation expectation) {
        return new ScenarioStep(Kind.VOICE_BIOMETRIC, assertionToken, expectation);
    }
}
