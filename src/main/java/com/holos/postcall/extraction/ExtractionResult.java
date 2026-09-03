package com.holos.postcall.extraction;

import java.util.Map;

/**
 * The validated outcome of one extraction call: only keys that were declared in the schema, each
 * holding a value that actually parsed as its field's declared type. A field a provider did not
 * answer, answered with an unparseable value, or answered outside a selector's closed option list
 * simply has no entry here — a partial result, not a failure, the same "discard, don't guess"
 * handling {@code IntentInferenceGateway} already applies to an out-of-vocabulary intent proposal.
 */
public record ExtractionResult(Map<String, String> fieldValues, boolean validationPassed) {

    public ExtractionResult(Map<String, String> fieldValues) { this(fieldValues, true); }

    public ExtractionResult {
        fieldValues = fieldValues == null ? Map.of() : Map.copyOf(fieldValues);
    }

    public static ExtractionResult empty() {
        return new ExtractionResult(Map.of());
    }
}
