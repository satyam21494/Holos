package com.holos.sessions;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.holos.service.BankingVoiceAgentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Seeds real calls through the real {@code BankingVoiceAgentService} write path (the same
 * "seed through the real write path, assert through the real HTTP path" shape
 * {@code QaApiTest}/{@code PostCallAnalysisApiTest} already established) and reads them back
 * through {@code CallHistoryController}. Each test uses its own tenant id rather than a shared
 * fixture — {@code call_sessions} accumulates real rows from every other test in this suite that
 * ever starts a call, so a tenant-scoped assertion is the only reliable one.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CallHistoryApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BankingVoiceAgentService bankingVoiceAgentService;

    @Test
    void listsCompletedAndActiveCallsNewestFirst() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-1", "+15551234567", "", "VOICE", "call-hist-tenant");
        bankingVoiceAgentService.endSession("call-hist-1");
        bankingVoiceAgentService.startSession(
                "call-hist-2", "+15551234567", "", "VOICE", "call-hist-tenant");

        mockMvc.perform(get("/api/v1/tenants/call-hist-tenant/calls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].sessionId", is("call-hist-2")))
                .andExpect(jsonPath("$.content[0].status", is("ACTIVE")))
                .andExpect(jsonPath("$.content[1].sessionId", is("call-hist-1")))
                .andExpect(jsonPath("$.content[1].status", is("COMPLETED")))
                .andExpect(jsonPath("$.content[1].durationSeconds").exists())
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void statusFilterNarrowsTheList() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-filter-1", "+15551234567", "", "VOICE", "call-hist-filter-tenant");
        bankingVoiceAgentService.endSession("call-hist-filter-1");
        bankingVoiceAgentService.startSession(
                "call-hist-filter-2", "+15551234567", "", "VOICE", "call-hist-filter-tenant");

        mockMvc.perform(get("/api/v1/tenants/call-hist-filter-tenant/calls?status=ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].sessionId", is("call-hist-filter-2")));
    }

    @Test
    void queryIsServerSidePagedAndCsvExportIncludesEveryMatchingCall() throws Exception {
        String tenant = "call-hist-search-tenant";
        bankingVoiceAgentService.startSession("call-hist-search-1", "+15550000001", "", "VOICE", tenant);
        bankingVoiceAgentService.startSession("call-hist-search-2", "+15550000002", "", "VOICE", tenant);

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/calls?query=00000&size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/calls/export?query=00000"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("call-hist-search-1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("call-hist-search-2")));
    }

    @Test
    void readsOneCallByIdAndAnUnknownOrOtherTenantsCallIs404() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-owner-call", "+15551234567", "", "VOICE", "call-hist-owner-tenant");

        mockMvc.perform(get("/api/v1/tenants/call-hist-owner-tenant/calls/call-hist-owner-call"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("call-hist-owner-call")))
                .andExpect(jsonPath("$.tenantId", is("call-hist-owner-tenant")));

        mockMvc.perform(get("/api/v1/tenants/call-hist-not-owner/calls/call-hist-owner-call"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/tenants/call-hist-owner-tenant/calls/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void usageBreakdownReflectsRealRecordedUsage() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-usage-1", "+15551234567", "", "VOICE", "call-hist-usage-tenant");
        bankingVoiceAgentService.endSession("call-hist-usage-1");

        mockMvc.perform(get("/api/v1/tenants/call-hist-usage-tenant/calls/call-hist-usage-1/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("call-hist-usage-1")))
                .andExpect(jsonPath("$.components[0].component", is("VOICE_INFRA")))
                .andExpect(jsonPath("$.components[0].unit", is("min")));
    }

    @Test
    void usageForAnUnknownCallIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/call-hist-usage-tenant/calls/does-not-exist/usage"))
                .andExpect(status().isNotFound());
    }

    /** A chat session is not voice infrastructure — {@code BankingVoiceAgentService.endSession}
     * skips {@code UsageComponent.VOICE_INFRA} recording for a {@code CallSession} whose channel is
     * {@code CHAT} rather than billing text conversation minutes as if they were a phone call.
     * Contrast with {@link #usageBreakdownReflectsRealRecordedUsage} above, which is the same call
     * shape but on the {@code VOICE} channel and does record it. */
    @Test
    void aChatSessionRecordsNoVoiceInfraUsage() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-chat-usage-1", "web-chat", "", "CHAT", "call-hist-chat-usage-tenant");
        bankingVoiceAgentService.endSession("call-hist-chat-usage-1");

        mockMvc.perform(get("/api/v1/tenants/call-hist-chat-usage-tenant/calls/call-hist-chat-usage-1/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("call-hist-chat-usage-1")))
                .andExpect(jsonPath("$.components", hasSize(0)));
    }

    @Test
    void transcriptReflectsRealRedactedTurnsInOrder() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-transcript-1", "+15551234567", "", "VOICE", "call-hist-transcript-tenant");
        bankingVoiceAgentService.handleCustomerUtterance("call-hist-transcript-1", "What is my balance?");

        mockMvc.perform(get("/api/v1/tenants/call-hist-transcript-tenant/calls/call-hist-transcript-1/transcript"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId", is("call-hist-transcript-1")))
                .andExpect(jsonPath("$.entries[0].sequenceNumber", is(1)))
                .andExpect(jsonPath("$.entries[0].speaker", is("customer")))
                .andExpect(jsonPath("$.entries[0].text", is("What is my balance?")));
    }

    @Test
    void transcriptForAnUnknownOrOtherTenantsCallIs404() throws Exception {
        bankingVoiceAgentService.startSession(
                "call-hist-transcript-owner", "+15551234567", "", "VOICE", "call-hist-transcript-owner-tenant");

        mockMvc.perform(get(
                        "/api/v1/tenants/call-hist-transcript-not-owner/calls/call-hist-transcript-owner/transcript"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(
                        "/api/v1/tenants/call-hist-transcript-owner-tenant/calls/does-not-exist/transcript"))
                .andExpect(status().isNotFound());
    }
}
