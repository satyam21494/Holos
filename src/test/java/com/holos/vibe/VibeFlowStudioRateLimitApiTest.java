package com.holos.vibe;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The M1 regression test — a dedicated Spring context with a tightened
 * {@code agent.vibe-studio.rate-limit.max-per-hour} so this doesn't have to send 21 real requests
 * to prove the limiter works.
 */
@SpringBootTest(properties = {
        "agent.vibe-studio.rate-limit.max-per-hour=2"
})
@AutoConfigureMockMvc
class VibeFlowStudioRateLimitApiTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String OBJECTIVE_BODY = """
            {
              "objective": "Report a power outage and route unresolved cases to support.",
              "context": "Residential electricity support in India"
            }
            """;

    @Test
    void aTenantExceedingTheHourlyGenerationLimitGetsTooManyRequests() throws Exception {
        String tenant = "vibe-rate-limit-tenant";
        String agentId = createAgent(tenant, "utilities");
        String path = "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/vibe/generations";

        mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isCreated());
        // Third request within the same hour, same tenant, exceeds max-per-hour=2.
        mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void aDifferentTenantIsNotAffectedByAnotherTenantsRateLimit() throws Exception {
        String tenantA = "vibe-rate-limit-tenant-a";
        String tenantB = "vibe-rate-limit-tenant-b";
        String agentA = createAgent(tenantA, "utilities");
        String agentB = createAgent(tenantB, "utilities");

        mockMvc.perform(post("/api/v1/tenants/" + tenantA + "/agents/" + agentA + "/vibe/generations")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/tenants/" + tenantA + "/agents/" + agentA + "/vibe/generations")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/tenants/" + tenantA + "/agents/" + agentA + "/vibe/generations")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isTooManyRequests());

        // Tenant A being rate-limited must not affect tenant B's own budget.
        mockMvc.perform(post("/api/v1/tenants/" + tenantB + "/agents/" + agentB + "/vibe/generations")
                        .contentType(MediaType.APPLICATION_JSON).content(OBJECTIVE_BODY))
                .andExpect(status().isCreated());
    }

    private String createAgent(String tenant, String industry) throws Exception {
        org.springframework.test.web.servlet.MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rate limit test\",\"industry\":\"" + industry + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(result.getResponse().getContentAsString()).path("agentId").asText();
    }
}
