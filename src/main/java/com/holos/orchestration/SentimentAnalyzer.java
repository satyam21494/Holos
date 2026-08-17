package com.holos.orchestration;

import com.holos.domain.SentimentSignal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Keyword-based frustration and distress detection.
 *
 * <p>This exists to route a struggling customer to a person sooner, so it is tuned to over-detect
 * rather than under-detect: a false positive costs one unnecessary human transfer, a false negative
 * leaves someone stuck with a bot. It is not a general sentiment model and must never gate what a
 * workflow is permitted to do.
 */
@Component
public class SentimentAnalyzer {

    private static final List<String> DISTRESS = List.of(
            "help me", "please help", "desperate", "emergency", "scared", "terrified",
            "i can't afford", "i cant afford", "lost my job", "no money", "crying"
    );

    private static final List<String> FRUSTRATION = List.of(
            "frustrated", "ridiculous", "unacceptable", "useless", "terrible", "awful",
            "third time", "fourth time", "again and again", "keep telling", "nobody helps",
            "no one helps", "fed up", "sick of", "waste of time", "speak to a person",
            "real person", "stupid bot", "this is a joke"
    );

    public SentimentSignal analyze(String utterance) {
        String text = utterance == null ? "" : utterance.toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            return SentimentSignal.NEUTRAL;
        }
        if (DISTRESS.stream().anyMatch(text::contains)) {
            return SentimentSignal.DISTRESSED;
        }
        if (FRUSTRATION.stream().anyMatch(text::contains)) {
            return SentimentSignal.FRUSTRATED;
        }
        return SentimentSignal.NEUTRAL;
    }
}
