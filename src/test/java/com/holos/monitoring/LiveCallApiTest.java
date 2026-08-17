package com.holos.monitoring;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.domain.SentimentSignal;
import com.holos.flagging.CallFlagPolicyService;
import com.holos.service.BankingVoiceAgentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Starts a real call through the real {@code BankingVoiceAgentService} bean and reads it back
 * through the real HTTP path — the same "seed through the real write path, assert through the real
 * HTTP path" shape {@code QaApiTest}/{@code PostCallAnalysisApiTest} already established for their
 * own read paths.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LiveCallApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BankingVoiceAgentService bankingVoiceAgentService;

    @Autowired
    private CallFlagPolicyService callFlagPolicyService;

    @Test
    void readsALiveCallsTranscriptAndSentiment() throws Exception {
        bankingVoiceAgentService.startSession(
                "live-api-call-1", "+15551234567", "", "VOICE", "live-api-tenant");
        bankingVoiceAgentService.handleCustomerUtterance(
                "live-api-call-1", "This is ridiculous, I want to speak to a real person");

        mockMvc.perform(get("/api/v1/tenants/live-api-tenant/calls/live-api-call-1/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("live-api-call-1")))
                .andExpect(jsonPath("$.tenantId", is("live-api-tenant")))
                .andExpect(jsonPath("$.sentiment", is("FRUSTRATED")))
                .andExpect(jsonPath("$.flaggedForReview", is(false)))
                .andExpect(jsonPath("$.transcript", hasItem(
                        "customer: This is ridiculous, I want to speak to a real person")));
    }

    @Test
    void aCallIsAutoFlaggedOnceItsTenantsConfiguredThresholdIsReached() throws Exception {
        callFlagPolicyService.configure("live-api-flag-tenant", SentimentSignal.FRUSTRATED);
        bankingVoiceAgentService.startSession(
                "live-api-flag-call", "+15551234567", "", "VOICE", "live-api-flag-tenant");
        bankingVoiceAgentService.handleCustomerUtterance(
                "live-api-flag-call", "This is ridiculous, I want to speak to a real person");

        mockMvc.perform(get("/api/v1/tenants/live-api-flag-tenant/calls/live-api-flag-call/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flaggedForReview", is(true)))
                .andExpect(jsonPath("$.flagReason", is("SENTIMENT_THRESHOLD_REACHED")));
    }

    @Test
    void aCallBelongingToAnotherTenantIsA404() throws Exception {
        bankingVoiceAgentService.startSession(
                "live-api-owner-call", "+15551234567", "", "VOICE", "live-api-owner");

        mockMvc.perform(get("/api/v1/tenants/live-api-not-owner/calls/live-api-owner-call/live"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anUnknownSessionIdIsA404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/live-api-unknown/calls/does-not-exist/live"))
                .andExpect(status().isNotFound());
    }
}
