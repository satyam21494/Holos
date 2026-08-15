package com.bankvoiceagent.workflow;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Reads a digit sequence a caller spoke aloud.
 *
 * <p>People read a meter dial digit by digit — "four eight nine zero zero" — not as a compound
 * number, and speech recognition frequently returns those as words rather than digits. A workflow
 * that only matches {@code \d+} therefore fails on the most common way the value is actually said,
 * loops asking again, and looks broken.
 *
 * <p>Handles the spoken forms that matter in practice: plain digits, "oh" and "nought" for zero, and
 * the "double four" / "triple seven" constructions common in Indian and British English. Compound
 * numbers ("forty-eight thousand") are deliberately not parsed — they are rare for dial readings and
 * ambiguous enough that guessing wrong would submit a wrong reading, which is worse than asking
 * again.
 */
public final class SpokenNumbers {

    private static final Map<String, String> DIGITS = Map.ofEntries(
            Map.entry("zero", "0"),
            Map.entry("oh", "0"),
            Map.entry("o", "0"),
            Map.entry("nought", "0"),
            Map.entry("naught", "0"),
            Map.entry("one", "1"),
            Map.entry("two", "2"),
            Map.entry("three", "3"),
            Map.entry("four", "4"),
            Map.entry("five", "5"),
            Map.entry("six", "6"),
            Map.entry("seven", "7"),
            Map.entry("eight", "8"),
            Map.entry("nine", "9")
    );

    private static final Map<String, Integer> REPEATS = Map.of(
            "double", 2,
            "triple", 3,
            "treble", 3
    );

    private SpokenNumbers() {
    }

    /**
     * Extracts a digit string of {@code minDigits}..{@code maxDigits} length, or empty when the
     * utterance does not clearly contain one.
     */
    public static Optional<String> digits(String utterance, int minDigits, int maxDigits) {
        if (utterance == null || utterance.isBlank()) {
            return Optional.empty();
        }

        StringBuilder collected = new StringBuilder();
        int pendingRepeat = 1;

        for (String token : tokenize(utterance)) {
            Integer repeat = REPEATS.get(token);
            if (repeat != null) {
                pendingRepeat = repeat;
                continue;
            }

            String digit = DIGITS.get(token);
            if (digit == null && token.chars().allMatch(Character::isDigit)) {
                // Already-numeric tokens can be mixed in: "4 8 nine zero zero".
                digit = token;
            }
            if (digit == null) {
                // A word that is not part of a number ends the run, so "my reading is four eight
                // and my name is nine" cannot accidentally concatenate.
                pendingRepeat = 1;
                continue;
            }

            collected.append(digit.repeat(pendingRepeat));
            pendingRepeat = 1;

            if (collected.length() > maxDigits) {
                // Longer than any plausible reading — refuse rather than truncate into a wrong value.
                return Optional.empty();
            }
        }

        String value = collected.toString();
        return value.length() >= minDigits && value.length() <= maxDigits
                ? Optional.of(value)
                : Optional.empty();
    }

    private static List<String> tokenize(String utterance) {
        return List.of(utterance
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .split("\\s+"));
    }
}
