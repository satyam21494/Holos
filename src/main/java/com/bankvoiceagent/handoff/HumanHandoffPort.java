package com.bankvoiceagent.handoff;

/**
 * Provider boundary for reaching a human.
 *
 * <p>Implementations must not throw for provider failures: a transfer that cannot be placed is an
 * ordinary outcome and is reported as a rejected {@link HandoffResult}, so the runtime can tell the
 * customer something useful instead of dropping the call on an exception.
 */
public interface HumanHandoffPort {

    HandoffResult transfer(HandoffRequest request);

    String providerName();
}
