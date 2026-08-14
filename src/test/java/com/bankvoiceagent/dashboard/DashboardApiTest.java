package com.bankvoiceagent.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankvoiceagent.balance.BalanceInquiryRepository;
import com.bankvoiceagent.card.CardBlockRepository;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.loan.LoanEmiInquiryRepository;
import com.bankvoiceagent.service.BankingVoiceAgentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BankingVoiceAgentService bankingVoiceAgentService;

    @Autowired
    private CardBlockRepository cardBlockRepository;

    @Autowired
    private BalanceInquiryRepository balanceInquiryRepository;

    @Autowired
    private LoanEmiInquiryRepository loanEmiInquiryRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        cardBlockRepository.deleteAll();
        balanceInquiryRepository.deleteAll();
        loanEmiInquiryRepository.deleteAll();
    }

    @Test
    void servesDashboardPageAndApi() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard.html"));

        String page = mockMvc.perform(get("/dashboard.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("Holos Operations")
                .contains("/api/v1/admin/dashboard")
                .contains("/assets/dashboard.js")
                .contains("Recent Calls")
                .contains("Audit Logs");
    }

    @Test
    void dashboardReportsCallsWorkflowsAndAuditLogs() throws Exception {
        String sessionId = "dashboard_card_1001";
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "dashboard_card_1001",
                                  "callerPhoneNumber": "+15550003333"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/sessions/{sessionId}/turns", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Please block my lost card"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/sessions/{sessionId}/secure-otp", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "otpCode": "654321"
                                }
                                """))
                .andExpect(status().isOk());

        // Card block now requires explicit confirmation before it executes.
        mockMvc.perform(post("/api/v1/ai/sessions/" + sessionId + "/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Yes, go ahead"
                                }
                                """))
                .andExpect(status().isOk());

        bankingVoiceAgentService.endSession(sessionId);

        String body = mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"completedCalls\"")
                .contains("\"blockedCardCases\":1")
                .contains("\"averageHandlingTimeSeconds\"")
                .contains("\"CARD_BLOCK\"")
                .contains("\"dashboard_card_1001\"")
                .contains("\"status\":\"BLOCKED\"")
                .contains("\"type\":\"CardBlocked\"")
                .contains("\"auditLogs\"");
    }
}
