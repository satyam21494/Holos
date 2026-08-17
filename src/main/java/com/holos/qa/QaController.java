package com.holos.qa;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The read path AI QA's checklist item called for — read-only, entirely additive to
 * {@link QaRunner} (the sole writer). Every route here carries {@code {tenantId}}, so entitlement
 * is enforced centrally by {@code TenantContextInterceptor} before any method below runs, the same
 * convention {@code PostCallAnalysisController} already follows for its own tenant-scoped reads —
 * not a new authorization model, and not a new route shape either
 * ({@code /api/v1/tenants/{tenantId}/qa/...} mirrors
 * {@code /api/v1/tenants/{tenantId}/post-call-analysis/...} directly).
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/qa")
public class QaController {

    private final QaRubricService rubricService;
    private final QaResultQueryService resultQueryService;

    public QaController(QaRubricService rubricService, QaResultQueryService resultQueryService) {
        this.rubricService = rubricService;
        this.resultQueryService = resultQueryService;
    }

    @GetMapping("/rubrics")
    public List<QaRubricResponse> rubrics(@PathVariable String tenantId) {
        return rubricService.listForTenant(tenantId).stream()
                .map(rubric -> QaRubricResponse.from(rubric, rubricService.readCriteria(rubric)))
                .toList();
    }

    @GetMapping("/rubrics/{name}")
    public QaRubricResponse rubric(@PathVariable String tenantId, @PathVariable String name) {
        QaRubric rubric = rubricService.require(tenantId, name);
        return QaRubricResponse.from(rubric, rubricService.readCriteria(rubric));
    }

    /** {@code sessionId} narrows to one call's results; omitted, every result the tenant has, newest first. */
    @GetMapping("/results")
    public List<QaResultResponse> results(
            @PathVariable String tenantId, @RequestParam(required = false) String sessionId
    ) {
        return resultQueryService.listForTenant(tenantId, sessionId).stream()
                .map(result -> QaResultResponse.from(result, resultQueryService.readCriterionResults(result)))
                .toList();
    }

    @GetMapping("/results/{resultId}")
    public QaResultResponse result(@PathVariable String tenantId, @PathVariable String resultId) {
        QaResult result = resultQueryService.requireForTenant(tenantId, resultId);
        return QaResultResponse.from(result, resultQueryService.readCriterionResults(result));
    }
}
