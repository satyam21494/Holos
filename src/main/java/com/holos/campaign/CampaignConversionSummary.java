package com.holos.campaign;

/** {@code conversionRate} is a stored component, not a derived method — Jackson's record support
 * only serializes canonical components, so a plain {@code conversionRate()} accessor computed from
 * the other fields would silently vanish from the JSON response (the same reason
 * {@code QaPortfolioSummary.averageScore} is stored rather than computed on read).
 *
 * <p>{@code conversionRate} is {@code null}, not {@code 0}, when nothing has completed yet — the
 * same "null, not zero" discipline used elsewhere in this codebase (e.g.
 * {@code QaResultQueryService}'s portfolio average) for "nothing to average from" versus
 * "averaged to zero". */
public record CampaignConversionSummary(
        long totalTargets,
        long completedTargets,
        long convertedTargets,
        Double conversionRate
) {

    public static CampaignConversionSummary of(long totalTargets, long completedTargets, long convertedTargets) {
        Double conversionRate = completedTargets == 0 ? null : (double) convertedTargets / completedTargets;
        return new CampaignConversionSummary(totalTargets, completedTargets, convertedTargets, conversionRate);
    }
}
