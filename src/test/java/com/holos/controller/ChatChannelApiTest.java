package com.holos.controller;

import static org.hamcrest.Matchers.is;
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
 * Stage 7's chat channel: {@code /api/v1/ai/sessions} is the same route
 * {@code BankingWorkflowApiTest} already exercises end to end for balance/card/loan workflows —
 * this test is narrower, proving only the channel-specific behavior {@link AiOrchestratorController}'s
 * own javadoc claims: a session started here carries channel {@code "CHAT"}. Realtime-transport-skip
 * and usage-billing-skip for that channel are proved separately, closer to where they're
 * implemented (BankingVoiceAgentServiceTest, CallHistoryApiTest) rather than re-asserted here.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ChatChannelApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aSessionStartedThroughTheAiOrchestratorCarriesTheChatChannel() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "chat_channel_1001",
                                  "callerPhoneNumber": "web-chat-user"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("chat_channel_1001")))
                .andExpect(jsonPath("$.channel", is("CHAT")));
    }

    @Test
    void aTextTurnOverThisApiReturnsARealAgentReplyWithNoAudioInvolved() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "chat_channel_1002",
                                  "callerPhoneNumber": "web-chat-user"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/sessions/chat_channel_1002/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "What can you help me with?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").exists())
                .andExpect(jsonPath("$.intent").exists());
    }
}
