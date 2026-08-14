package com.bankvoiceagent.service;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Deterministic yes/no reading of a confirmation reply. Consequential actions must never be
 * unlocked by a model's interpretation of consent, so this is plain keyword matching that fails
 * to {@link Reply#UNCLEAR} rather than guessing.
 */
@Component
public class ConfirmationInterpreter {

    public enum Reply { AFFIRMATIVE, NEGATIVE, UNCLEAR }

    private static final List<String> AFFIRMATIVE = List.of(
            "yes", "yeah", "yep", "yup", "correct", "confirm", "confirmed", "go ahead",
            "please do", "do it", "that's right", "thats right", "sure", "ok", "okay", "proceed"
    );

    private static final List<String> NEGATIVE = List.of(
            "no", "nope", "don't", "dont", "do not", "cancel", "stop", "wait", "not now",
            "never mind", "nevermind", "hold on", "that's wrong", "thats wrong"
    );

    public Reply interpret(String utterance) {
        String text = utterance == null ? "" : utterance.toLowerCase(Locale.ROOT).trim();
        if (text.isBlank()) {
            return Reply.UNCLEAR;
        }

        boolean negative = NEGATIVE.stream().anyMatch(text::contains);
        boolean affirmative = AFFIRMATIVE.stream().anyMatch(keyword -> containsWord(text, keyword));

        // A reply carrying both signals ("yes, but wait") is not consent.
        if (negative) {
            return Reply.NEGATIVE;
        }
        return affirmative ? Reply.AFFIRMATIVE : Reply.UNCLEAR;
    }

    private boolean containsWord(String text, String keyword) {
        if (keyword.contains(" ")) {
            return text.contains(keyword);
        }
        // Word-boundary match so "no" does not match inside "nothing" and "ok" not inside "broke".
        return text.matches(".*\\b" + keyword + "\\b.*");
    }
}
