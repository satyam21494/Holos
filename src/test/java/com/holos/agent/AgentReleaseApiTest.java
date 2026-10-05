package com.holos.agent;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** Reviews, rollback, release history and revision checks over HTTP, the way the editor calls them. */
@SpringBootTest
@AutoConfigureMockMvc
class AgentReleaseApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String base(String tenant) {
        return "/api/v1/tenants/" + tenant + "/agents";
    }

    private String agent(String tenant) throws Exception {
        String body = mockMvc.perform(post(base(tenant)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Release agent\", \"industry\": \"utilities\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("agentId").asText();
    }

    private String graph(String label) {
        return "{\"nodes\": [{\"id\": \"submit\", \"phase\": \"INTAKE\", \"workflowKey\": \"meter_reading_submission\","
                + " \"label\": \"" + label + "\"}], \"edges\": []}";
    }

    private JsonNode version(String tenant, String agentId, String label) throws Exception {
        String body = mockMvc.perform(post(base(tenant) + "/" + agentId + "/versions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentType\": \"CONVERSATION_FLOW\", \"graph\": " + graph(label) + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private void publish(String tenant, String agentId, String versionId) throws Exception {
        mockMvc.perform(post(base(tenant) + "/" + agentId + "/versions/" + versionId + "/publish")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"publishedBy\": \"release-manager\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("PRODUCTION")));
    }

    @Test
    void twoWindowsEditingOneDraftTheSecondGetsAConflictNamingTheCurrentRevision() throws Exception {
        String tenant = "release-api-conflict";
        String agentId = agent(tenant);
        JsonNode created = version(tenant, agentId, "original");
        String url = base(tenant) + "/" + agentId + "/versions/" + created.get("versionId").asText();
        long loaded = created.get("revision").asLong();

        // Window A saves first, with the revision both windows loaded.
        String savedBody = mockMvc.perform(put(url).header("If-Match", String.valueOf(loaded))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"graph\": " + graph("window A") + ", \"toolBindings\": []}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long next = objectMapper.readTree(savedBody).get("revision").asLong();
        org.assertj.core.api.Assertions.assertThat(next).isGreaterThan(loaded);

        // Window B still holds the old revision: refused, nothing overwritten.
        mockMvc.perform(put(url).header("If-Match", "\"" + loaded + "\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"graph\": " + graph("window B") + ", \"toolBindings\": []}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Version changed elsewhere")))
                .andExpect(jsonPath("$.currentRevision", is((int) next)))
                .andExpect(jsonPath("$.detail", containsString("Reload it before saving")));
        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.graph.nodes[0].label", is("window A")));

        // Retrying with the revision it was told about succeeds.
        mockMvc.perform(put(url).header("If-Match", String.valueOf(next))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"graph\": " + graph("window B") + ", \"toolBindings\": []}"))
                .andExpect(status().isOk());
    }

    @Test
    void aSaveWithoutIfMatchStaysUncheckedAndABadIfMatchIsRejected() throws Exception {
        String tenant = "release-api-unchecked";
        String agentId = agent(tenant);
        JsonNode created = version(tenant, agentId, "original");
        String url = base(tenant) + "/" + agentId + "/versions/" + created.get("versionId").asText();

        mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"graph\": " + graph("unchecked") + ", \"toolBindings\": []}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(url).header("If-Match", "latest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"graph\": " + graph("x") + ", \"toolBindings\": []}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reviewsAreWrittenByTheServerAndSurfaceWhetherTheyStillApply() throws Exception {
        String tenant = "release-api-reviews";
        String agentId = agent(tenant);
        JsonNode created = version(tenant, agentId, "v1");
        String url = base(tenant) + "/" + agentId + "/versions/" + created.get("versionId").asText();

        mockMvc.perform(get(url + "/reviews")).andExpect(status().isOk())
                .andExpect(jsonPath("$.reviews", hasSize(0))).andExpect(jsonPath("$.approved", is(false)))
                .andExpect(jsonPath("$.required", is(false)));

        // The body has no reviewer field; with no authenticated principal there is no one to attribute
        // the review to, so it is refused rather than recorded under a name the caller made up.
        mockMvc.perform(post(url + "/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\": \"APPROVED\", \"note\": \"fine\", \"reviewer\": \"someone-i-made-up\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aRollbackOverHttpRestoresTheEarlierVersionAndTheHistoryShowsIt() throws Exception {
        String tenant = "release-api-rollback";
        String agentId = agent(tenant);
        String first = version(tenant, agentId, "first").get("versionId").asText();
        publish(tenant, agentId, first);
        String second = version(tenant, agentId, "second").get("versionId").asText();
        publish(tenant, agentId, second);

        mockMvc.perform(post(base(tenant) + "/" + agentId + "/versions/" + first + "/rollback")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"second drops calls\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restored.versionId", is(first)))
                .andExpect(jsonPath("$.restored.status", is("PRODUCTION")))
                .andExpect(jsonPath("$.retiredVersionIds[0]", is(second)));

        mockMvc.perform(get(base(tenant) + "/" + agentId + "/versions/" + second))
                .andExpect(jsonPath("$.status", is("ARCHIVED")));
        mockMvc.perform(get(base(tenant) + "/" + agentId + "/release-history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].type", is("ROLLED_BACK_TO")))
                .andExpect(jsonPath("$.events[0].note", is("second drops calls")))
                .andExpect(jsonPath("$.rollbackTargets[0].versionId", is(second)));

        // A rollback needs a reason, and a never-live version is not a target.
        mockMvc.perform(post(base(tenant) + "/" + agentId + "/versions/" + second + "/rollback")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"\"}"))
                .andExpect(status().isBadRequest());
        String draft = version(tenant, agentId, "draft").get("versionId").asText();
        mockMvc.perform(post(base(tenant) + "/" + agentId + "/versions/" + draft + "/rollback")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"try\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherTenantsRollbackAndHistoryAreNotFound() throws Exception {
        String tenant = "release-api-isolation";
        String agentId = agent(tenant);
        String first = version(tenant, agentId, "first").get("versionId").asText();
        publish(tenant, agentId, first);

        mockMvc.perform(get("/api/v1/tenants/release-api-isolation-other/agents/" + agentId + "/release-history"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/tenants/release-api-isolation-other/agents/" + agentId + "/versions/" + first + "/rollback")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"x\"}"))
                .andExpect(status().isNotFound());
    }
}
