package com.holos.vibe;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** HTTP contract for the review-first Vibe Agent Studio lifecycle. */
@SpringBootTest
@AutoConfigureMockMvc
class VibeFlowStudioApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void generatesAConstrainedProposalAndAppliesItAsANewDraftVersion() throws Exception {
        String tenant = "vibe-flow-apply";
        String agentId = createAgent(tenant, "utilities");

        MvcResult generated = mockMvc.perform(post(generationPath(tenant, agentId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "objective": "Report a power outage and route unresolved cases to support.",
                                  "context": "Residential electricity support in India",
                                  "requestedBy": "designer@holos"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("VALIDATED")))
                .andExpect(jsonPath("$.provider", is("deterministic")))
                .andExpect(jsonPath("$.graph.nodes", hasSize(1)))
                .andExpect(jsonPath("$.graph.nodes[0].phase", is("INTAKE")))
                .andExpect(jsonPath("$.graph.nodes[0].workflowKey", is("outage_report")))
                .andReturn();
        String generationId = field(generated, "generationId");

        mockMvc.perform(get(generationPath(tenant, agentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].generationId", is(generationId)));

        MvcResult applied = mockMvc.perform(post(generationPath(tenant, agentId) + "/" + generationId + "/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + "\"appliedBy\":\"designer@holos\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generation.status", is("APPLIED")))
                .andExpect(jsonPath("$.generation.appliedVersionId", containsString("ver_")))
                .andExpect(jsonPath("$.version.status", is("DRAFT")))
                .andExpect(jsonPath("$.version.agentType", is("CONVERSATION_FLOW")))
                .andExpect(jsonPath("$.version.graph.nodes[0].workflowKey", is("outage_report")))
                .andReturn();
        String versionId = objectMapper.readTree(applied.getResponse().getContentAsString())
                .path("version").path("versionId").asText();

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionId", is(versionId)))
                .andExpect(jsonPath("$.status", is("DRAFT")));

        // Application is idempotent: retrying returns the same draft instead of minting a second one.
        mockMvc.perform(post(generationPath(tenant, agentId) + "/" + generationId + "/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version.versionId", is(versionId)));
    }

    @Test
    void rejectionRemainsAuditableAndCannotLaterBecomeADraft() throws Exception {
        String tenant = "vibe-flow-reject";
        String agentId = createAgent(tenant, "utilities");
        MvcResult generated = mockMvc.perform(post(generationPath(tenant, agentId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"objective\":\"Explain a utility bill\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String generationId = field(generated, "generationId");

        mockMvc.perform(post(generationPath(tenant, agentId) + "/" + generationId + "/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rejectedBy\":\"reviewer@holos\",\"reason\":\"Needs a different handoff policy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("REJECTED")))
                .andExpect(jsonPath("$.rejectionReason", is("Needs a different handoff policy")));

        mockMvc.perform(post(generationPath(tenant, agentId) + "/" + generationId + "/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("validated Vibe proposal")));

        mockMvc.perform(get("/api/v1/tenants/not-the-owner/agents/" + agentId + "/vibe/generations/" + generationId))
                .andExpect(status().isNotFound());
    }

    @Test
    void toolBindingsOutsideTheAgentsIndustryAreRejectedBeforeGeneration() throws Exception {
        String tenant = "vibe-flow-tool-scope";
        String agentId = createAgent(tenant, "utilities");

        mockMvc.perform(post(generationPath(tenant, agentId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"objective\":\"Help with a bill\",\"toolBindings\":[\"block_card\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("not available for industry")));

        mockMvc.perform(get(generationPath(tenant, agentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private String createAgent(String tenant, String industry) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Vibe support\",\"industry\":\"" + industry + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return field(result, "agentId");
    }

    private String generationPath(String tenant, String agentId) {
        return "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/vibe/generations";
    }

    private String field(MvcResult result, String field) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path(field).asText();
    }
}
