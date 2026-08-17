package com.holos.qa;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Real rubrics registered through {@code QaRubricService} and real result rows saved directly
 * through the repository — the same "seed through the real write path, read through the real HTTP
 * path" shape {@code PostCallAnalysisApiTest} already established for its own read path. Each test
 * uses its own tenant id rather than a shared fixture with manual cleanup, the same convention.
 */
@SpringBootTest
@AutoConfigureMockMvc
class QaApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QaRubricService rubricService;

    @Autowired
    private QaResultRepository resultRepository;

    @Test
    void aTenantWithNoRubricsSeesAnEmptyList() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/qa-api-empty/qa/rubrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listsARegisteredRubricWithItsCriteriaAndSamplingConfig() throws Exception {
        rubricService.register("qa-api-rubrics", "standard-qa", "Standard QA rubric", List.of(
                new RubricCriterion("tone", "Professional tone?", 1.0, 5)
        ));
        rubricService.configureSampling("qa-api-rubrics", "standard-qa", 50, 30, null, null);

        mockMvc.perform(get("/api/v1/tenants/qa-api-rubrics/qa/rubrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("standard-qa")))
                .andExpect(jsonPath("$[0].enabled", is(true)))
                .andExpect(jsonPath("$[0].criteria", hasSize(1)))
                .andExpect(jsonPath("$[0].criteria[0].key", is("tone")))
                .andExpect(jsonPath("$[0].sampleRatePercent", is(50)))
                .andExpect(jsonPath("$[0].minDurationSeconds", is(30)));
    }

    @Test
    void readsOneRubricByName() throws Exception {
        rubricService.register("qa-api-one-rubric", "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));

        mockMvc.perform(get("/api/v1/tenants/qa-api-one-rubric/qa/rubrics/standard-qa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("standard-qa")))
                .andExpect(jsonPath("$.rubricId", is(notNullValue())));
    }

    @Test
    void anUnknownRubricNameIsA404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/qa-api-unknown-rubric/qa/rubrics/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aRubricBelongingToAnotherTenantIsA404NotA403() throws Exception {
        rubricService.register("qa-api-owner", "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));

        mockMvc.perform(get("/api/v1/tenants/qa-api-not-owner/qa/rubrics/standard-qa"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsResultsForATenantFilteredBySessionId() throws Exception {
        String tenant = "qa-api-results";
        resultRepository.save(new QaResult(
                tenant, "call-1", "qar_1", "{\"tone\":{\"score\":4,\"evidenceSequenceNumber\":1}}",
                new BigDecimal("80.00")));
        resultRepository.save(new QaResult(
                tenant, "call-2", "qar_1", "{\"tone\":{\"score\":2,\"evidenceSequenceNumber\":1}}",
                new BigDecimal("40.00")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/results")
                        .param("sessionId", "call-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sessionId", is("call-1")))
                .andExpect(jsonPath("$[0].overallScore", is(80.00)))
                .andExpect(jsonPath("$[0].criterionResults.tone.score", is(4)));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void readsOneResultById() throws Exception {
        String tenant = "qa-api-result-detail";
        QaResult result = resultRepository.save(new QaResult(
                tenant, "call-1", "qar_1", "{\"tone\":{\"score\":4,\"evidenceSequenceNumber\":1}}",
                new BigDecimal("80.00")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/results/" + result.getResultId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultId", is(result.getResultId())))
                .andExpect(jsonPath("$.criterionResults.tone.evidenceSequenceNumber", is(1)));
    }

    @Test
    void aResultWithANullOverallScoreReturnsNull() throws Exception {
        String tenant = "qa-api-null-score";
        QaResult result = resultRepository.save(new QaResult(tenant, "call-1", "qar_1", "{}", null));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/results/" + result.getResultId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScore").value(nullValue()));
    }

    @Test
    void aResultBelongingToAnotherTenantIsA404() throws Exception {
        QaResult result = resultRepository.save(new QaResult(
                "qa-api-result-owner", "call-1", "qar_1", "{}", null));

        mockMvc.perform(get("/api/v1/tenants/qa-api-result-not-owner/qa/results/" + result.getResultId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void portfolioAveragesOnlyScoredResultsAndCountsThoseBelowThreshold() throws Exception {
        String tenant = "qa-api-portfolio";
        resultRepository.save(new QaResult(tenant, "call-1", "qar_1", "{}", new BigDecimal("80.00")));
        resultRepository.save(new QaResult(tenant, "call-2", "qar_1", "{}", new BigDecimal("40.00")));
        resultRepository.save(new QaResult(tenant, "call-3", "qar_1", "{}", null));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/portfolio").param("threshold", "70"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalResults", is(3)))
                .andExpect(jsonPath("$.scoredResults", is(2)))
                .andExpect(jsonPath("$.averageScore", is(60.00)))
                .andExpect(jsonPath("$.threshold", is(70.0)))
                .andExpect(jsonPath("$.flaggedCount", is(1)));
    }

    @Test
    void aTenantWithNoScoredResultsHasANullPortfolioAverage() throws Exception {
        String tenant = "qa-api-portfolio-empty";
        resultRepository.save(new QaResult(tenant, "call-1", "qar_1", "{}", null));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/portfolio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scoredResults", is(0)))
                .andExpect(jsonPath("$.averageScore").value(nullValue()))
                .andExpect(jsonPath("$.flaggedCount", is(0)));
    }

    @Test
    void flaggedDrillDownReturnsOnlyBelowThresholdWorstFirst() throws Exception {
        String tenant = "qa-api-flagged";
        resultRepository.save(new QaResult(tenant, "call-good", "qar_1", "{}", new BigDecimal("90.00")));
        resultRepository.save(new QaResult(tenant, "call-bad", "qar_1", "{}", new BigDecimal("30.00")));
        resultRepository.save(new QaResult(tenant, "call-worse", "qar_1", "{}", new BigDecimal("10.00")));
        resultRepository.save(new QaResult(tenant, "call-unscored", "qar_1", "{}", null));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/qa/portfolio/flagged").param("threshold", "70"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].sessionId", is("call-worse")))
                .andExpect(jsonPath("$[1].sessionId", is("call-bad")));
    }

    @Test
    void flaggedDrillDownIsTenantScoped() throws Exception {
        resultRepository.save(new QaResult(
                "qa-api-flagged-owner", "call-1", "qar_1", "{}", new BigDecimal("10.00")));

        mockMvc.perform(get("/api/v1/tenants/qa-api-flagged-not-owner/qa/portfolio/flagged"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
