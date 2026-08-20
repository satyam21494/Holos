package com.holos.onboarding;

/**
 * @param key         a stable machine key, for a client to key its own UI state or copy off
 * @param label       what the console shows the step as
 * @param complete    computed fresh from real state on every request — see {@link OnboardingService}'s
 *                     own javadoc for why nothing here is tracked separately from the thing it means
 * @param applicable  false only for {@code dlt_registered} on a non-India tenant — an inapplicable
 *                     step is never shown as incomplete, since there is nothing to complete
 * @param note        one line explaining what would make this step complete, or why it does not
 *                     apply — never left for a client to infer from {@code key} alone
 */
public record OnboardingStepResponse(String key, String label, boolean complete, boolean applicable, String note) {
}
