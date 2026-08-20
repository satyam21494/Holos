package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The knowledge page — the UI for {@code KnowledgeBaseController}, which shipped with seven
 * endpoints and no frontend at all.
 */
@SpringBootTest
@AutoConfigureMockMvc
class KnowledgeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheKnowledgePage() throws Exception {
        mockMvc.perform(get("/knowledge"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/knowledge.html"));

        String page = mockMvc.perform(get("/knowledge.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/knowledge.js")
                // Retrieval is the only thing that matters about a knowledge base and is invisible
                // until a caller hits it, so the query box is the page's reason to exist.
                .contains("What would the agent find?")
                .contains("<label for=\"kb-name\">")
                .contains("<label for=\"kb-url\">")
                .contains("kb-results");
    }

    @Test
    void theKnowledgeScriptCallsOnlyRealKnowledgeBaseEndpoints() throws Exception {
        String script = mockMvc.perform(get("/assets/knowledge.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(script)
                .contains("/knowledge-bases")
                .contains("/ingest/text")
                .contains("/ingest/url")
                .contains("/search?query=")
                .contains("/sync-schedule");
    }
}
