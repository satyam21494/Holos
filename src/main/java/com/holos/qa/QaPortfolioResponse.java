package com.holos.qa;

import java.math.BigDecimal;

public record QaPortfolioResponse(
        String tenantId,
        long totalResults,
        long scoredResults,
        BigDecimal averageScore,
        double threshold,
        long flaggedCount
) {

    public static QaPortfolioResponse from(String tenantId, double threshold, QaPortfolioSummary summary) {
        return new QaPortfolioResponse(
                tenantId, summary.totalResults(), summary.scoredResults(), summary.averageScore(),
                threshold, summary.flaggedCount()
        );
    }
}
