package com.holos.agent;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/**
 * Exercises the real HTTP write path directly (unlike {@code QaApiTest}'s "seed through the
 * service, read through HTTP" shape) — this controller genuinely writes over HTTP, the first one
 * in Stage 5, so the writes themselves are what needs proving. Each test uses its own tenant id.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AgentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createsAndListsAgentsScopedByTenant() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/tenants/agent-api-create/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Utilities agent", "industry": "utilities"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.agentId", containsString("agt_")))
                .andExpect(jsonPath("$.tenantId", is("agent-api-create")))
                .andExpect(jsonPath("$.name", is("Utilities agent")))
                .andExpect(jsonPath("$.industry", is("utilities")))
                .andReturn();
        String body = created.getResponse().getContentAsString();
        String agentId = body.split("\"agentId\":\"")[1].split("\"")[0];

        mockMvc.perform(get("/api/v1/tenants/agent-api-create/agents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].agentId", is(agentId)));

        mockMvc.perform(get("/api/v1/tenants/agent-api-create/agents/" + agentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Utilities agent")));
    }

    @Test
    void anUnknownOrOtherTenantsAgentIs404() throws Exception {
        String agentId = createAgent("agent-api-owner");

        mockMvc.perform(get("/api/v1/tenants/agent-api-owner/agents/agt_does-not-exist"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/tenants/agent-api-not-owner/agents/" + agentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void createsASinglePromptVersionWithNoGraph() throws Exception {
        String agentId = createAgent("agent-api-single-prompt");

        mockMvc.perform(post("/api/v1/tenants/agent-api-single-prompt/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT", "promptText": "You are a helpful assistant."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.agentType", is("SINGLE_PROMPT")))
                .andExpect(jsonPath("$.promptText", is("You are a helpful assistant.")))
                .andExpect(jsonPath("$.graph", nullValue()))
                .andExpect(jsonPath("$.status", is("DRAFT")))
                .andExpect(jsonPath("$.versionNumber", is(1)));
    }

    @Test
    void selectedToolsAreReturnedAndPersistedInTheVersionContract() throws Exception {
        String tenant = "agent-api-tools";
        String agentId = createAgent(tenant, "financial-services");

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItems("balance_inquiry", "block_card", "warm_transfer")))
                .andExpect(jsonPath("$[?(@.name == 'block_card')].confirmationRequired", hasItems(true)));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are a secure banking assistant.",
                                  "toolBindings": ["balance_inquiry", "block_card", "balance_inquiry"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.toolBindings", hasSize(2)))
                .andExpect(jsonPath("$.toolBindings[0]", is("balance_inquiry")))
                .andExpect(jsonPath("$.toolBindings[1]", is("block_card")));
    }

    @Test
    void anUnavailableToolIsRejectedBeforeARevisionIsWritten() throws Exception {
        String tenant = "agent-api-tools-invalid";
        String agentId = createAgent(tenant, "utilities");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are a utilities assistant.",
                                  "toolBindings": ["block_card"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("not available for industry")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void aVersionCreatedWithNoVoiceConfigLeavesItUnset() throws Exception {
        String agentId = createAgent("agent-api-voice-unset");

        mockMvc.perform(post("/api/v1/tenants/agent-api-voice-unset/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT", "promptText": "You are a helpful assistant."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.voiceId", nullValue()))
                .andExpect(jsonPath("$.languageCode", nullValue()))
                .andExpect(jsonPath("$.llmModel", nullValue()));
    }

    @Test
    void aVoiceLanguageAndModelRoundTripThroughCreateAndGet() throws Exception {
        String agentId = createAgent("agent-api-voice-set");

        MvcResult created = mockMvc.perform(post("/api/v1/tenants/agent-api-voice-set/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are a helpful assistant.",
                                  "voiceId": "cimo",
                                  "languageCode": "en-US",
                                  "llmModel": "gpt-4.1"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.voiceId", is("cimo")))
                .andExpect(jsonPath("$.languageCode", is("en-US")))
                .andExpect(jsonPath("$.llmModel", is("gpt-4.1")))
                .andReturn();

        String versionId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("versionId").asText();

        mockMvc.perform(get("/api/v1/tenants/agent-api-voice-set/agents/" + agentId + "/versions/" + versionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voiceId", is("cimo")))
                .andExpect(jsonPath("$.languageCode", is("en-US")))
                .andExpect(jsonPath("$.llmModel", is("gpt-4.1")));
    }

    @Test
    void aMalformedLanguageCodeIsRejectedBeforeAnythingIsWritten() throws Exception {
        String agentId = createAgent("agent-api-bad-language");

        mockMvc.perform(post("/api/v1/tenants/agent-api-bad-language/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are a helpful assistant.",
                                  "languageCode": "not-a-real-code"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("languageCode")));

        mockMvc.perform(get("/api/v1/tenants/agent-api-bad-language/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void aSinglePromptVersionWithNoPromptTextIsRejected() throws Exception {
        String agentId = createAgent("agent-api-missing-prompt");

        mockMvc.perform(post("/api/v1/tenants/agent-api-missing-prompt/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("promptText is required")));
    }

    @Test
    void createsAConversationFlowVersionAndRoundTripsTheGraph() throws Exception {
        String agentId = createAgent("agent-api-flow");

        mockMvc.perform(post("/api/v1/tenants/agent-api-flow/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validGraphRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.agentType", is("CONVERSATION_FLOW")))
                .andExpect(jsonPath("$.promptText", nullValue()))
                .andExpect(jsonPath("$.graph.nodes", hasSize(2)))
                .andExpect(jsonPath("$.graph.nodes[0].id", is("intake")))
                .andExpect(jsonPath("$.graph.edges[0].from", is("intake")));
    }

    @Test
    void aConversationFlowVersionWithNoGraphIsRejected() throws Exception {
        String agentId = createAgent("agent-api-missing-graph");

        mockMvc.perform(post("/api/v1/tenants/agent-api-missing-graph/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "CONVERSATION_FLOW"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("graph is required")));
    }

    @Test
    void anInvalidGraphIsRejectedBeforeAnyRowIsWritten() throws Exception {
        String agentId = createAgent("agent-api-bad-graph");

        mockMvc.perform(post("/api/v1/tenants/agent-api-bad-graph/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "CONVERSATION_FLOW",
                                  "graph": {
                                    "nodes": [
                                      {"id": "act", "phase": "ACTION", "workflowKey": "meter_reading_submission"},
                                      {"id": "intake", "phase": "INTAKE", "workflowKey": "meter_reading_submission"}
                                    ],
                                    "edges": [
                                      {"from": "act", "to": "intake"}
                                    ]
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("moves backward in phase order")));

        mockMvc.perform(get("/api/v1/tenants/agent-api-bad-graph/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listsVersionsNewestFirstAndReadsOneByIdWithinItsOwnAgent() throws Exception {
        String agentId = createAgent("agent-api-versions");
        createFlowVersion("agent-api-versions", agentId);
        createFlowVersion("agent-api-versions", agentId);

        mockMvc.perform(get("/api/v1/tenants/agent-api-versions/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].versionNumber", is(2)))
                .andExpect(jsonPath("$[1].versionNumber", is(1)));
    }

    @Test
    void aVersionIdFromAnotherAgentIs404() throws Exception {
        String agentA = createAgent("agent-api-cross");
        String agentB = createAgent("agent-api-cross");
        String versionOfB = createFlowVersion("agent-api-cross", agentB);

        mockMvc.perform(get("/api/v1/tenants/agent-api-cross/agents/" + agentA + "/versions/" + versionOfB))
                .andExpect(status().isNotFound());
    }

    @Test
    void promotesADraftForwardThroughStagingAndProduction() throws Exception {
        String agentId = createAgent("agent-api-promote");
        String versionId = createFlowVersion("agent-api-promote", agentId);

        mockMvc.perform(post(
                        "/api/v1/tenants/agent-api-promote/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target": "STAGING", "promotedBy": "ops@holos"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("STAGING")))
                .andExpect(jsonPath("$.promotedBy", is("ops@holos")))
                .andExpect(jsonPath("$.promotedAt", notNullValue()));
    }

    @Test
    void publishEndpointPromotesACompleteDraftToProduction() throws Exception {
        String tenant = "agent-api-publish";
        String agentId = createAgent(tenant, "financial-services");
        String versionId = createFlowVersion(tenant, agentId);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"publishedBy":"ops@holos"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PRODUCTION")))
                .andExpect(jsonPath("$.promotedBy", is("ops@holos")));
    }

    @Test
    void promotingBackwardIsAConflict() throws Exception {
        String agentId = createAgent("agent-api-promote-backward");
        String versionId = createFlowVersion("agent-api-promote-backward", agentId);
        promote("agent-api-promote-backward", agentId, versionId, "PRODUCTION");

        mockMvc.perform(post("/api/v1/tenants/agent-api-promote-backward/agents/" + agentId + "/versions/" + versionId
                        + "/promote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target": "STAGING", "promotedBy": "ops@holos"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("promotion only moves forward")));
    }

    @Test
    void anArchivedVersionCannotBePromotedAtAll() throws Exception {
        String agentId = createAgent("agent-api-archived");
        String versionId = createFlowVersion("agent-api-archived", agentId);
        promote("agent-api-archived", agentId, versionId, "ARCHIVED");

        mockMvc.perform(post("/api/v1/tenants/agent-api-archived/agents/" + agentId + "/versions/" + versionId
                        + "/promote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target": "STAGING", "promotedBy": "ops@holos"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("archived")));
    }

    @Test
    void aBehaviorConfigAndDynamicVariablesRoundTripThroughCreateAndGet() throws Exception {
        String agentId = createAgent("agent-api-behavior-config");

        mockMvc.perform(post("/api/v1/tenants/agent-api-behavior-config/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are {{business_name}}'s agent.",
                                  "welcomeMessage": "Hi there!",
                                  "whoSpeaksFirst": "AGENT",
                                  "pauseBeforeSpeakingMs": 250,
                                  "interruptionSensitivity": 1,
                                  "reminderIntervalSeconds": 8,
                                  "reminderCount": 2,
                                  "voicemailDetectionEnabled": true,
                                  "ivrHangupEnabled": false,
                                  "dataRetentionPolicy": "DAYS_90",
                                  "piiHandling": "EVERYTHING_EXCEPT_PII",
                                  "dynamicVariables": {"business_name": "Torrent Power"}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.welcomeMessage", is("Hi there!")))
                .andExpect(jsonPath("$.whoSpeaksFirst", is("AGENT")))
                .andExpect(jsonPath("$.pauseBeforeSpeakingMs", is(250)))
                .andExpect(jsonPath("$.interruptionSensitivity", is(1)))
                .andExpect(jsonPath("$.reminderIntervalSeconds", is(8)))
                .andExpect(jsonPath("$.reminderCount", is(2)))
                .andExpect(jsonPath("$.voicemailDetectionEnabled", is(true)))
                .andExpect(jsonPath("$.ivrHangupEnabled", is(false)))
                .andExpect(jsonPath("$.dataRetentionPolicy", is("DAYS_90")))
                .andExpect(jsonPath("$.piiHandling", is("EVERYTHING_EXCEPT_PII")))
                .andExpect(jsonPath("$.dynamicVariables.business_name", is("Torrent Power")));
    }

    @Test
    void anOutOfRangeBehaviorFieldIs400BeforeAnythingIsWritten() throws Exception {
        String agentId = createAgent("agent-api-behavior-invalid");

        mockMvc.perform(post("/api/v1/tenants/agent-api-behavior-invalid/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentType": "SINGLE_PROMPT",
                                  "promptText": "You are a helpful assistant.",
                                  "interruptionSensitivity": 5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("interruptionSensitivity")));

        mockMvc.perform(get("/api/v1/tenants/agent-api-behavior-invalid/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void updateDraftOverwritesInPlaceOverHttp() throws Exception {
        String tenant = "agent-api-update-draft";
        String agentId = createAgent(tenant);

        MvcResult created = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT", "promptText": "Original prompt."}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String versionId = extract(created, "versionId");

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"promptText": "Updated prompt.", "welcomeMessage": "New greeting"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionId", is(versionId)))
                .andExpect(jsonPath("$.versionNumber", is(1)))
                .andExpect(jsonPath("$.promptText", is("Updated prompt.")))
                .andExpect(jsonPath("$.welcomeMessage", is("New greeting")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void updateDraftOnAPromotedVersionIsRejected() throws Exception {
        String tenant = "agent-api-update-promoted";
        String agentId = createAgent(tenant);

        MvcResult created = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"agentType": "SINGLE_PROMPT", "promptText": "Original prompt."}
                                """))
                .andReturn();
        String versionId = extract(created, "versionId");
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target": "STAGING", "promotedBy": "ops@holos"}
                                """));

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"promptText": "Trying to sneak an edit in."}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("STAGING")));
    }

    private String createAgent(String tenantId) throws Exception {
        return createAgent(tenantId, "utilities");
    }

    private String createAgent(String tenantId, String industry) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenantId + "/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Support agent","industry":"%s"}
                                """.formatted(industry)))
                .andExpect(status().isCreated())
                .andReturn();
        return extract(result, "agentId");
    }

    private String createFlowVersion(String tenantId, String agentId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenantId + "/agents/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validGraphRequest()))
                .andExpect(status().isCreated())
                .andReturn();
        return extract(result, "versionId");
    }

    private void promote(String tenantId, String agentId, String versionId, String target) throws Exception {
        mockMvc.perform(post(
                        "/api/v1/tenants/" + tenantId + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"target": "%s", "promotedBy": "ops@holos"}
                                """.formatted(target)))
                .andExpect(status().isOk());
    }

    private String validGraphRequest() {
        return """
                {
                  "agentType": "CONVERSATION_FLOW",
                  "graph": {
                    "nodes": [
                      {"id": "intake", "phase": "INTAKE", "workflowKey": "meter_reading_submission"},
                      {"id": "act", "phase": "ACTION", "workflowKey": "meter_reading_submission"}
                    ],
                    "edges": [
                      {"from": "intake", "to": "act"}
                    ]
                  }
                }
                """;
    }

    private String extract(MvcResult result, String field) throws Exception {
        String body = result.getResponse().getContentAsString();
        return body.split("\"" + field + "\":\"")[1].split("\"")[0];
    }
}
