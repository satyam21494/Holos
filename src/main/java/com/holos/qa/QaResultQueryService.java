package com.holos.qa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.qa.scoring.CriterionResult;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped reads over stored AI QA results — the read half of AI QA's "storing results" work,
 * the same shape {@code PostCallAnalysisResultQueryService} already established for post-call
 * analysis. {@link QaRunner} is the sole writer; nothing here mutates state.
 */
@Service
public class QaResultQueryService {

    private final QaResultRepository resultRepository;
    private final ObjectMapper objectMapper;

    public QaResultQueryService(QaResultRepository resultRepository, ObjectMapper objectMapper) {
        this.resultRepository = resultRepository;
        this.objectMapper = objectMapper;
    }

    /** {@code sessionId} narrows to one call's results when supplied; every one of the tenant's results otherwise. */
    public List<QaResult> listForTenant(String tenantId, String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            return resultRepository.findByTenantIdAndSessionIdOrderByEvaluatedAtDesc(tenantId, sessionId);
        }
        return resultRepository.findByTenantIdOrderByEvaluatedAtDesc(tenantId);
    }

    /**
     * Filters by tenant and result id together, so a result belonging to another tenant and one
     * that never existed are indistinguishable to the caller.
     */
    public QaResult requireForTenant(String tenantId, String resultId) {
        return resultRepository.findByTenantIdAndResultId(tenantId, resultId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown result: " + resultId));
    }

    /**
     * Combined across every rubric the tenant has, not broken down per rubric — {@code overallScore}
     * is always normalized to the same 0–100 scale regardless of which rubric produced it (see
     * {@code QaRunner.computeOverallScore}), so the average is numerically coherent even though it
     * mixes rubrics that may score different things. A per-rubric breakdown is real, deferred work,
     * not attempted here.
     */
    public QaPortfolioSummary portfolioSummary(String tenantId, double threshold) {
        List<QaResult> results = listForTenant(tenantId, null);
        List<QaResult> scored = results.stream().filter(result -> result.getOverallScore() != null).toList();
        BigDecimal averageScore = scored.isEmpty() ? null : average(scored);
        long flaggedCount = scored.stream()
                .filter(result -> result.getOverallScore().doubleValue() < threshold)
                .count();
        return new QaPortfolioSummary(results.size(), scored.size(), averageScore, flaggedCount);
    }

    /** Every scored result below {@code threshold}, worst first — the drill-down a portfolio score points into. */
    public List<QaResult> flaggedForTenant(String tenantId, double threshold) {
        return listForTenant(tenantId, null).stream()
                .filter(result -> result.getOverallScore() != null && result.getOverallScore().doubleValue() < threshold)
                .sorted(Comparator.comparing(QaResult::getOverallScore))
                .toList();
    }

    private BigDecimal average(List<QaResult> scored) {
        double mean = scored.stream().mapToDouble(result -> result.getOverallScore().doubleValue()).average()
                .orElseThrow();
        return BigDecimal.valueOf(mean).setScale(2, RoundingMode.HALF_UP);
    }

    public Map<String, CriterionResult> readCriterionResults(QaResult result) {
        try {
            return objectMapper.readValue(
                    result.getCriterionResultsJson(), new TypeReference<Map<String, CriterionResult>>() { });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize AI QA result.", exception);
        }
    }
}
