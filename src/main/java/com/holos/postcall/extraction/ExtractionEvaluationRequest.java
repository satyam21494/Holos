package com.holos.postcall.extraction;

import com.holos.postcall.AnalysisField;
import java.util.List;

/**
 * Bounded input for one extraction call.
 *
 * <p>{@code redactedTranscript} is already redacted (it is built from
 * {@code call_transcript_entries}, which only ever holds redacted text) and the gateway truncates it
 * to a configured maximum before it leaves the process, so prompt size stays predictable and no raw
 * OTP, PIN, CVV, or card number can reach a provider — the same discipline
 * {@code IntentInferenceRequest} already applies to a live utterance.
 *
 * @param redactedTranscript redacted, length-bounded transcript text
 * @param fields              the closed set of fields the provider must answer against
 */
public record ExtractionEvaluationRequest(String redactedTranscript, List<AnalysisField> fields) {

    public ExtractionEvaluationRequest {
        fields = fields == null ? List.of() : List.copyOf(fields);
    }
}
