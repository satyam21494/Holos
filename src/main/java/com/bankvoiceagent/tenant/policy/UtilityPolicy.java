package com.bankvoiceagent.tenant.policy;

import java.util.Set;

/**
 * Per-tenant operating rules for the utilities workflows.
 *
 * <p>These exist because the same code has to serve distribution companies whose rules genuinely
 * differ. An industrial-heavy network's plausible monthly consumption is not a domestic one's;
 * disconnection practice is set by each state regulator; and some utilities do not accept a
 * self-submitted reading at all. Holding them as constants meant onboarding a second discom required
 * a code change, which is the opposite of a platform.
 *
 * @param enabledWorkflows        workflow keys this tenant exposes; empty means all registered ones
 * @param implausibleIncrease     consumption jump above which a reading is questioned
 * @param meterDigitsMin          shortest plausible reading, used when parsing speech
 * @param meterDigitsMax          longest plausible reading; also what keeps a card number from
 *                                being captured as a reading
 * @param notableIncreaseRatio    bill increase worth explaining unprompted
 * @param acceptsSelfReadings     whether customers may submit their own readings at all
 */
public record UtilityPolicy(
        Set<String> enabledWorkflows,
        long implausibleIncrease,
        int meterDigitsMin,
        int meterDigitsMax,
        double notableIncreaseRatio,
        boolean acceptsSelfReadings
) {

    /**
     * Conservative defaults for a domestic electricity network. A tenant whose numbers differ
     * overrides them; a tenant that has not been configured still behaves sensibly rather than
     * failing, because an unconfigured threshold must not mean "accept anything".
     */
    public static UtilityPolicy defaults() {
        return new UtilityPolicy(Set.of(), 50_000L, 3, 8, 1.3d, true);
    }

    /**
     * Payment cards are 13–19 digits. Keeping the longest configurable reading below that is what
     * makes "a card number can never be captured as a meter reading" structural rather than a matter
     * of getting the configuration right — so a tenant cannot raise the bound into card territory,
     * and the deployment fails at startup rather than at the moment a customer reads a card aloud.
     */
    public static final int MAX_METER_DIGITS = 12;

    public UtilityPolicy {
        enabledWorkflows = enabledWorkflows == null ? Set.of() : Set.copyOf(enabledWorkflows);
        if (meterDigitsMin < 1 || meterDigitsMax < meterDigitsMin) {
            throw new IllegalArgumentException("Meter digit bounds must be a sane range.");
        }
        if (meterDigitsMax > MAX_METER_DIGITS) {
            throw new IllegalArgumentException("A meter reading may not be configured longer than "
                    + MAX_METER_DIGITS + " digits, because longer values overlap payment card numbers.");
        }
        if (implausibleIncrease <= 0) {
            throw new IllegalArgumentException("An implausible-increase threshold of zero would "
                    + "reject every reading; leave it unset to take the default.");
        }
    }

    /** A workflow is reachable when the tenant either enables it explicitly or restricts nothing. */
    public boolean allows(String workflowKey) {
        return enabledWorkflows.isEmpty() || enabledWorkflows.contains(workflowKey);
    }
}
