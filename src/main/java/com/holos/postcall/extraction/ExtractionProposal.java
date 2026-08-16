package com.holos.postcall.extraction;

import java.util.Map;

/**
 * A model's <em>proposal</em> for what a schema's fields evaluate to. Deliberately named a proposal,
 * not a result: it is untrusted input to {@link PostCallExtractionGateway}, which validates every
 * value against its field's declared type and closed key set before anything is kept — the same
 * "proposal, not result" discipline {@code IntentProposal} already establishes for intent inference.
 *
 * @param values     raw, unvalidated field key → value strings, exactly as the provider returned them
 * @param rationale  short explanation retained for the evaluation trace
 */
public record ExtractionProposal(Map<String, String> values, String rationale) {

    public ExtractionProposal {
        values = values == null ? Map.of() : Map.copyOf(values);
    }
}
