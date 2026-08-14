package com.bankvoiceagent.orchestration.inference;

import com.bankvoiceagent.domain.CallIntent;

/**
 * A model's <em>proposal</em> for what the customer wants. Deliberately named a proposal, not a
 * result: it is untrusted input to the deterministic pipeline, which validates and clamps it before
 * anything acts on it.
 *
 * <p>A proposal can only ever influence which intent is considered. It cannot raise a caller's
 * authentication level, clear an escalation, authorize a tool, or lower assessed risk.
 *
 * @param intent     one of the known {@link CallIntent} values; anything else is discarded upstream
 * @param confidence model-reported confidence, clamped by the pipeline before use
 * @param rationale  short explanation retained for the evaluation trace
 */
public record IntentProposal(
        CallIntent intent,
        double confidence,
        String rationale
) {
}
