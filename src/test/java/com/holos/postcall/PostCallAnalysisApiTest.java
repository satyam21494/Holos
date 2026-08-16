package com.holos.postcall;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Real schemas registered through {@code PostCallAnalysisSchemaService} and real result/delivery
 * rows saved directly through their repositories — the same "seed through the real write path, read
 * through the real HTTP path" shape {@code TenantPlatformApiTest} already established. Each test
 * uses its own tenant id rather than a shared fixture with manual cleanup, the same convention.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PostCallAnalysisApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PostCallAnalysisSchemaService schemaService;

    @Autowired
    private PostCallAnalysisResultRepository resultRepository;

    @Autowired
    private PostCallAnalysisDeliveryRepository deliveryRepository;

    @Test
    void aTenantWithNoSchemasSeesAnEmptyList() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/pca-api-empty/post-call-analysis/schemas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listsARegisteredSchemaWithItsFields() throws Exception {
        schemaService.register("pca-api-schemas", "standard-qa", "Standard QA schema", List.of(
                new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of())
        ));

        mockMvc.perform(get("/api/v1/tenants/pca-api-schemas/post-call-analysis/schemas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("standard-qa")))
                .andExpect(jsonPath("$[0].enabled", is(true)))
                .andExpect(jsonPath("$[0].fields", hasSize(1)))
                .andExpect(jsonPath("$[0].fields[0].key", is("offered_refund")));
    }

    @Test
    void readsOneSchemaByName() throws Exception {
        schemaService.register("pca-api-one-schema", "standard-qa", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));

        mockMvc.perform(get("/api/v1/tenants/pca-api-one-schema/post-call-analysis/schemas/standard-qa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("standard-qa")))
                .andExpect(jsonPath("$.schemaId", is(notNullValue())));
    }

    @Test
    void anUnknownSchemaNameIsA404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/pca-api-unknown-schema/post-call-analysis/schemas/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aSchemaBelongingToAnotherTenantIsA404NotA403() throws Exception {
        schemaService.register("pca-api-owner", "standard-qa", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));

        mockMvc.perform(get("/api/v1/tenants/pca-api-not-owner/post-call-analysis/schemas/standard-qa"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsResultsForATenantFilteredBySessionId() throws Exception {
        String tenant = "pca-api-results";
        resultRepository.save(new PostCallAnalysisResult(
                tenant, "call-1", "pcas_1", "{\"outcome\":\"resolved\"}"));
        resultRepository.save(new PostCallAnalysisResult(
                tenant, "call-2", "pcas_1", "{\"outcome\":\"escalated\"}"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/post-call-analysis/results")
                        .param("sessionId", "call-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sessionId", is("call-1")))
                .andExpect(jsonPath("$[0].fieldValues.outcome", is("resolved")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/post-call-analysis/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void readsOneResultByIdAndItsDeliveries() throws Exception {
        String tenant = "pca-api-result-detail";
        PostCallAnalysisResult result = resultRepository.save(new PostCallAnalysisResult(
                tenant, "call-1", "pcas_1", "{\"outcome\":\"resolved\"}"));
        deliveryRepository.save(new PostCallAnalysisDelivery(
                result.getResultId(), tenant, "https://example.com/hook", "{}"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/post-call-analysis/results/" + result.getResultId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultId", is(result.getResultId())))
                .andExpect(jsonPath("$.fieldValues.outcome", is("resolved")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/post-call-analysis/results/"
                        + result.getResultId() + "/deliveries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("PENDING")))
                .andExpect(jsonPath("$[0].webhookUrl", is("https://example.com/hook")));
    }

    @Test
    void aResultBelongingToAnotherTenantIsA404() throws Exception {
        PostCallAnalysisResult result = resultRepository.save(new PostCallAnalysisResult(
                "pca-api-result-owner", "call-1", "pcas_1", "{}"));

        mockMvc.perform(get("/api/v1/tenants/pca-api-result-not-owner/post-call-analysis/results/"
                        + result.getResultId()))
                .andExpect(status().isNotFound());
    }
}
