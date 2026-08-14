package com.bankvoiceagent.orchestration;

import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Coarse script-based language detection for routing and voice selection.
 *
 * <p>Deliberately simple and honest about its limits: it recognises the scripts Holos currently
 * ships voices for and otherwise reports the tenant default. It cannot distinguish languages that
 * share a script (Hindi and Marathi both being Devanagari), so callers must treat the result as a
 * routing hint, not a fact about the speaker.
 */
@Component
public class LanguageDetector {

    public static final String DEFAULT_LANGUAGE = "en-IN";

    public String detect(String utterance, String tenantDefaultLanguage) {
        String fallback = tenantDefaultLanguage == null || tenantDefaultLanguage.isBlank()
                ? DEFAULT_LANGUAGE
                : tenantDefaultLanguage;
        if (utterance == null || utterance.isBlank()) {
            return fallback;
        }

        for (int index = 0; index < utterance.length(); index++) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(utterance.charAt(index));
            if (Character.UnicodeBlock.DEVANAGARI.equals(block)) {
                return "hi-IN";
            }
            if (Character.UnicodeBlock.TAMIL.equals(block)) {
                return "ta-IN";
            }
            if (Character.UnicodeBlock.TELUGU.equals(block)) {
                return "te-IN";
            }
            if (Character.UnicodeBlock.BENGALI.equals(block)) {
                return "bn-IN";
            }
            if (Character.UnicodeBlock.ARABIC.equals(block)) {
                return "ar";
            }
        }

        return isLatin(utterance) ? fallback.toLowerCase(Locale.ROOT).startsWith("en") ? fallback : "en-IN" : fallback;
    }

    private boolean isLatin(String utterance) {
        return utterance.chars().anyMatch(Character::isLetter)
                && utterance.chars()
                        .filter(Character::isLetter)
                        .allMatch(codePoint -> Character.UnicodeBlock.BASIC_LATIN
                                .equals(Character.UnicodeBlock.of(codePoint)));
    }
}
