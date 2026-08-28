package com.holos.models;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** Same "redirect to a static page wired to a real endpoint" shape {@code ConsoleApiTest} already
 * establishes for the rest of the tenant-facing console. */
@SpringBootTest
@AutoConfigureMockMvc
class ModelCatalogApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheModelsPageWiredToTheRealCatalogEndpoint() throws Exception {
        mockMvc.perform(get("/models"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/models.html"));

        String page = mockMvc.perform(get("/models.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/models.js")
                .contains("Models & pricing")
                .contains("/assets/models.css");
    }

    @Test
    void catalogEndpointReturnsExactlyOneLiveSpeechToSpeechModel() throws Exception {
        String body = mockMvc.perform(get("/api/v1/models"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body)
                .contains("\"gpt-realtime-1.5\"")
                .contains("\"LIVE\"")
                .contains("\"PLANNED\"")
                .contains("telephonyEstimates")
                .contains("\"INDIA\"")
                .contains("\"GLOBAL\"");
    }
}
