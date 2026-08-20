package com.holos.knowledgebase;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Exercises {@link KnowledgeBaseController}'s real HTTP path — create, list, get, ingest (both
 * source types actually implemented), search, and scheduled re-sync — the same shape
 * {@code AgentApiTest} already established for Stage 5's builder API. Each test uses its own
 * tenant id.
 */
@SpringBootTest
@AutoConfigureMockMvc
class KnowledgeBaseApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsAndListsKnowledgeBasesScopedByTenant() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/tenants/kb-api-create/knowledge-bases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Billing FAQ", "sourceType": "TEXT"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.knowledgeBaseId", containsString("kb_")))
                .andExpect(jsonPath("$.tenantId", is("kb-api-create")))
                .andExpect(jsonPath("$.name", is("Billing FAQ")))
                .andExpect(jsonPath("$.sourceType", is("TEXT")))
                .andExpect(jsonPath("$.lastSyncedAt", nullValue()))
                .andReturn();
        String knowledgeBaseId = extract(created, "knowledgeBaseId");

        mockMvc.perform(get("/api/v1/tenants/kb-api-create/knowledge-bases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].knowledgeBaseId", is(knowledgeBaseId)));

        mockMvc.perform(get("/api/v1/tenants/kb-api-create/knowledge-bases/" + knowledgeBaseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Billing FAQ")));
    }

    @Test
    void aNameThatIsBlankIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/kb-api-validation/knowledge-bases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "sourceType": "TEXT"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownOrOtherTenantsKnowledgeBaseIs404() throws Exception {
        String knowledgeBaseId = createKnowledgeBase("kb-api-owner", "TEXT");

        mockMvc.perform(get("/api/v1/tenants/kb-api-owner/knowledge-bases/kb_does-not-exist"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/tenants/kb-api-not-owner/knowledge-bases/" + knowledgeBaseId))
                .andExpect(status().isNotFound());
    }

    @Test
    void ingestingTextStoresChunksRetrievableThroughSearch() throws Exception {
        String knowledgeBaseId = createKnowledgeBase("kb-api-ingest-text", "TEXT");

        mockMvc.perform(post("/api/v1/tenants/kb-api-ingest-text/knowledge-bases/" + knowledgeBaseId + "/ingest/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Your bill is due on the fifteenth of every month.", "sourceRef": "faq#1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].chunkId", containsString("chk_")))
                .andExpect(jsonPath("$[0].knowledgeBaseId", is(knowledgeBaseId)))
                .andExpect(jsonPath("$[0].sourceRef", is("faq#1")));

        mockMvc.perform(get("/api/v1/tenants/kb-api-ingest-text/knowledge-bases/" + knowledgeBaseId + "/search")
                        .param("query", "when is my bill due")
                        .param("topK", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].chunk.sourceRef", is("faq#1")))
                .andExpect(jsonPath("$[0].score", notNullValue()));
    }

    @Test
    void ingestingBlankTextIsRejectedByValidationBeforeReachingTheService() throws Exception {
        String knowledgeBaseId = createKnowledgeBase("kb-api-blank-text", "TEXT");

        mockMvc.perform(post("/api/v1/tenants/kb-api-blank-text/knowledge-bases/" + knowledgeBaseId + "/ingest/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Request validation failed")));
    }

    @Test
    void enablingScheduledSyncOnATextKnowledgeBaseIsRejected() throws Exception {
        String knowledgeBaseId = createKnowledgeBase("kb-api-schedule-wrong-type", "TEXT");

        mockMvc.perform(post("/api/v1/tenants/kb-api-schedule-wrong-type/knowledge-bases/" + knowledgeBaseId
                        + "/sync-schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cronSchedule": "0 0 * * * *"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("URL knowledge bases")));
    }

    @Test
    void enablingScheduledSyncOnAUrlKnowledgeBaseWithNoPriorIngestIsRejected() throws Exception {
        String knowledgeBaseId = createKnowledgeBase("kb-api-schedule-no-ingest", "URL");

        mockMvc.perform(post("/api/v1/tenants/kb-api-schedule-no-ingest/knowledge-bases/" + knowledgeBaseId
                        + "/sync-schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cronSchedule": "0 0 * * * *"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("ingest it at least once first")));
    }

    private String createKnowledgeBase(String tenantId, String sourceType) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenantId + "/knowledge-bases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Billing FAQ", "sourceType": "%s"}
                                """.formatted(sourceType)))
                .andExpect(status().isCreated())
                .andReturn();
        return extract(result, "knowledgeBaseId");
    }

    private String extract(MvcResult result, String field) throws Exception {
        String body = result.getResponse().getContentAsString();
        return body.split("\"" + field + "\":\"")[1].split("\"")[0];
    }
}
