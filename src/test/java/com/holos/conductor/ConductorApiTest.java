package com.holos.conductor;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * HTTP-level, with the real default {@link DisabledAgentDraftPort} — no {@code agent.conductor.draft.provider}
 * is configured for this test run. {@link OpenAiAgentDraftPortTest} and {@link ConductorServiceTest}
 * cover the openai-provider and successful-draft paths respectively, each at the layer where
 * mocking a real network/SSRF-guarded fetch is actually practical.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConductorApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void draftingIsServiceUnavailableWhenNoProviderIsConfigured() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/conductor-api-test/conductor/draft-agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"websiteUrl": "https://example.com"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title", containsString("not configured")));
    }

    @Test
    void aBlankWebsiteUrlIsRejectedBeforeAnyFetch() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/conductor-api-test/conductor/draft-agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"websiteUrl": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aPrivateAddressUrlIsRejectedBySafeUrlFetchersOwnGuard() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/conductor-api-test/conductor/draft-agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"websiteUrl": "http://127.0.0.1:9/private"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title", containsString("Could not fetch")));
    }
}
