package com.holos.qa;

import java.math.BigDecimal;

/**
 * A tenant's AI QA results, aggregated — see {@link QaResultQueryService#portfolioSummary} for how
 * this is computed and what it deliberately does not attempt (a per-rubric breakdown).
 *
 * @param totalResults  every {@link QaResult} row the tenant has, scored or not
 * @param scoredResults results whose {@code overallScore} isn't {@code null} — the only ones an
 *                       average can honestly include
 * @param averageScore  {@code null} when {@code scoredResults} is zero, the same "null, not zero"
 *                       discipline {@code QaRunner.computeOverallScore} already applies to a single
 *                       result — there is nothing honest to average
 * @param flaggedCount  how many scored results fall below the caller's threshold
 */
public record QaPortfolioSummary(long totalResults, long scoredResults, BigDecimal averageScore, long flaggedCount) {
}
