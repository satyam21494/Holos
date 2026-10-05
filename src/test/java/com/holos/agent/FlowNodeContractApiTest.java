package com.holos.agent;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

/** The node contract and the test-run trace, over HTTP: what the graph editor actually calls. */
@SpringBootTest
@AutoConfigureMockMvc
class FlowNodeContractApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String agent(String tenant) throws Exception {
        String body = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Contract agent\", \"industry\": \"utilities\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("agentId").asText();
    }

    private String versionRequest(String nodeJson) {
        return "{\"agentType\": \"CONVERSATION_FLOW\", \"graph\": {\"nodes\": [" + nodeJson + "], \"edges\": []}}";
    }

    @Test
    void savedNodeSettingsComeBackExactlyAsAuthored() throws Exception {
        String tenant = "flow-contract-api-roundtrip";
        String agentId = agent(tenant);

        String created = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(versionRequest("""
                                {"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission",
                                 "x": 10.0, "y": 20.0, "label": "Take the reading",
                                 "successMessage": "Thanks, got it.", "failureMessage": "Try that number again."}
                                """)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.graph.contractVersion", is(1)))
                .andExpect(jsonPath("$.graph.nodes[0].label", is("Take the reading")))
                .andExpect(jsonPath("$.graph.nodes[0].successMessage", is("Thanks, got it.")))
                .andExpect(jsonPath("$.graph.nodes[0].failureMessage", is("Try that number again.")))
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(created).get("versionId").asText();

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.graph.nodes[0].label", is("Take the reading")))
                .andExpect(jsonPath("$.graph.nodes[0].successMessage", is("Thanks, got it.")))
                .andExpect(jsonPath("$.graph.nodes[0].x", is(10.0)));
    }

    @Test
    void aSettingTheRuntimeCannotExecuteIsRefusedWithTheFieldNamed() throws Exception {
        String tenant = "flow-contract-api-unsupported";
        String agentId = agent(tenant);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(versionRequest("""
                                {"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission",
                                 "expression": "context.intent == 'support'"}
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Unsupported field 'expression'")))
                .andExpect(jsonPath("$.detail", containsString("graph.nodes[0]")));
    }

    @Test
    void anOverLongLabelIsRefusedWithAReadableReason() throws Exception {
        String tenant = "flow-contract-api-toolong";
        String agentId = agent(tenant);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(versionRequest("{\"id\": \"submit\", \"phase\": \"INTAKE\", "
                                + "\"workflowKey\": \"meter_reading_submission\", \"label\": \"" + "z".repeat(81) + "\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("label must be at most 80 characters")));
    }

    @Test
    void aFutureContractVersionIsNotSaved() throws Exception {
        String tenant = "flow-contract-api-version";
        String agentId = agent(tenant);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "CONVERSATION_FLOW", "graph": {"contractVersion": 2, "edges": [],
                                  "nodes": [{"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission"}]}}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Unsupported flow contract version 2")));
    }

    @Test
    void aTestRunReturnsItsTraceOverHttpAndAnotherTenantCannotReadIt() throws Exception {
        String tenant = "flow-contract-api-trace";
        String agentId = agent(tenant);
        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(versionRequest("""
                                {"id": "submit", "phase": "INTAKE", "workflowKey": "meter_reading_submission",
                                 "label": "Take the reading", "successMessage": "Reading received."}
                                """)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).get("versionId").asText();
        String sessionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/"
                        + versionId + "/test-sessions"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String sessionId = objectMapper.readTree(sessionBody).get("testSessionId").asText();
        String turns = "/api/v1/tenants/" + tenant + "/test-sessions/" + sessionId + "/turns";

        mockMvc.perform(post(turns).contentType(MediaType.APPLICATION_JSON).content("{\"text\": \"start\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trace.turn", is(1)))
                .andExpect(jsonPath("$.trace.nodeId", is("submit")))
                .andExpect(jsonPath("$.trace.nodeLabel", is("Take the reading")))
                .andExpect(jsonPath("$.trace.status", is("NEEDS_INPUT")));
        mockMvc.perform(post(turns).contentType(MediaType.APPLICATION_JSON).content("{\"text\": \"48900\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post(turns).contentType(MediaType.APPLICATION_JSON).content("{\"text\": \"yes\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Reading received.")))
                .andExpect(jsonPath("$.trace.messageOverridden", is(true)))
                .andExpect(jsonPath("$.trace.flowComplete", is(true)));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/test-sessions/" + sessionId + "/trace"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turns", hasSize(3)))
                .andExpect(jsonPath("$.nodes", hasSize(1)))
                .andExpect(jsonPath("$.nodes[0].runs", is(3)));

        mockMvc.perform(get("/api/v1/tenants/other-flow-contract-tenant/test-sessions/" + sessionId + "/trace"))
                .andExpect(status().isNotFound());
    }
}
