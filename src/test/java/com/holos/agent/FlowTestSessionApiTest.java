package com.holos.agent;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class FlowTestSessionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void startingATurnAndEndingATestSessionAllWorkOverHttp() throws Exception {
        String tenant = "flow-test-api-tenant";

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Meter reading agent", "industry": "utilities"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).get("agentId").asText();

        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "CONVERSATION_FLOW",
                                  "graph": {
                                    "nodes": [{"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission"}],
                                    "edges": []
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).get("versionId").asText();

        MvcResult startResult = mockMvc.perform(post(
                        "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/test-sessions"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.testSessionId").exists())
                .andReturn();
        String testSessionId = objectMapper.readTree(startResult.getResponse().getContentAsString())
                .get("testSessionId").asText();
        org.assertj.core.api.Assertions.assertThat(testSessionId).startsWith("test_");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "start"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("NEEDS_INPUT")))
                .andExpect(jsonPath("$.flowComplete", is(false)));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "48900"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("NEEDS_CONFIRMATION")));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "yes"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andExpect(jsonPath("$.flowComplete", is(true)))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("48900")));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "hello again"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void aSinglePromptVersionIs400OverHttpNotSilentlyIgnored() throws Exception {
        String tenant = "flow-test-api-single-prompt-tenant";

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Prompt agent", "industry": "utilities"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).get("agentId").asText();

        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT", "promptText": "You are a helpful assistant."}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).get("versionId").asText();

        mockMvc.perform(post(
                        "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/test-sessions"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", org.hamcrest.Matchers.containsString("SINGLE_PROMPT")));
    }

    @Test
    void aBlankTurnIs400() throws Exception {
        String tenant = "flow-test-api-blank-turn-tenant";

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Meter reading agent", "industry": "utilities"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).get("agentId").asText();

        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "CONVERSATION_FLOW",
                                  "graph": {
                                    "nodes": [{"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission"}],
                                    "edges": []
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).get("versionId").asText();

        String testSessionId = objectMapper.readTree(mockMvc.perform(post(
                                "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/test-sessions"))
                        .andReturn().getResponse().getContentAsString())
                .get("testSessionId").asText();

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/test-sessions/" + testSessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "  "}
                                """))
                .andExpect(status().isBadRequest());
    }
}
