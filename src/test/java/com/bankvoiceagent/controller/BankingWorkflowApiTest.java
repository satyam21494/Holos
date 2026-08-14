package com.bankvoiceagent.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.VerifiedAuthenticationFixture;
import com.bankvoiceagent.balance.BalanceInquiryRepository;
import com.bankvoiceagent.card.CardBlockRepository;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.loan.LoanEmiInquiryRepository;
import com.bankvoiceagent.service.CustomerAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BankingWorkflowApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CardBlockRepository cardBlockRepository;

    @Autowired
    private BalanceInquiryRepository balanceInquiryRepository;

    @Autowired
    private LoanEmiInquiryRepository loanEmiInquiryRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private CustomerAuthService customerAuthService;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        cardBlockRepository.deleteAll();
        balanceInquiryRepository.deleteAll();
        loanEmiInquiryRepository.deleteAll();
    }

    @Test
    void exposesCardBlockEndpoint() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "card-api-success",
                "+15552001001"
        );
        String body = mockMvc.perform(post("/api/v1/card-block-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "authenticationSessionId": "%s",
                                  "callSessionId": "card-api-success",
                                  "reason": "Customer reported stolen card"
                                }
                                """.formatted(
                                authentication.customerId(),
                                authentication.authenticationId()
                        )))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).contains("\"status\":\"BLOCKED\"");
    }

    @Test
    void exposesBalanceInquiryEndpoint() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "balance-api-success",
                "+15552002002"
        );
        String body = mockMvc.perform(post("/api/v1/balance-inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "authenticationSessionId": "%s",
                                  "callSessionId": "balance-api-success",
                                  "accountType": "SAVINGS"
                                }
                                """.formatted(
                                authentication.customerId(),
                                authentication.authenticationId()
                        )))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"status\":\"COMPLETED\"")
                .contains("\"maskedAccountNumber\":\"****6789\"");
    }

    @Test
    void exposesLoanEmiInquiryEndpoint() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "loan-api-success",
                "+15552003003"
        );
        String body = mockMvc.perform(post("/api/v1/loan-emi-inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "authenticationSessionId": "%s",
                                  "callSessionId": "loan-api-success",
                                  "loanType": "HOME_LOAN"
                                }
                                """.formatted(
                                authentication.customerId(),
                                authentication.authenticationId()
                        )))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"status\":\"COMPLETED\"")
                .contains("\"maskedLoanAccountNumber\":\"****2222\"");
    }

    @Test
    void aiOrchestratorRoutesVerifiedBalanceInquiry() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "ai_call_1001",
                                  "callerPhoneNumber": "+15551234567"
                                }
                                """))
                .andExpect(status().isOk());

        String firstTurn = mockMvc.perform(post("/api/v1/ai/sessions/ai_call_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "What is my savings balance?"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(firstTurn)
                .contains("\"intent\":\"BALANCE_INQUIRY\"")
                .contains("secure keypad")
                .doesNotContain("654321");

        String secondTurn = mockMvc.perform(post("/api/v1/ai/sessions/ai_call_1001/secure-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "otpCode": "654321"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(secondTurn)
                .contains("\"toolName\":\"balance_inquiry\"")
                .contains("\"intent\":\"BALANCE_INQUIRY\"")
                .contains("128450.75");

        String memory = mockMvc.perform(get("/api/v1/ai/sessions/ai_call_1001/memory"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(memory)
                .contains("Tool executed: balance_inquiry")
                .doesNotContain("alex@example.com");
    }

    @Test
    void aiOrchestratorRoutesVerifiedBillPaymentThroughTheSpokenPath() throws Exception {
        // Regression: BILL_PAYMENT was missing from PolicyGuardrailService.requiresVerifiedCustomer,
        // so the spoken flow never reached executeWorkflow and only ever replied with the generic
        // "needs a verified banking workflow" line. The REST endpoints were unaffected.
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "ai_bill_1001",
                                  "callerPhoneNumber": "+15550003333"
                                }
                                """))
                .andExpect(status().isOk());

        String verificationPrompt = mockMvc.perform(post("/api/v1/ai/sessions/ai_bill_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "I want to pay my electricity bill"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(verificationPrompt)
                .contains("\"intent\":\"BILL_PAYMENT\"")
                .doesNotContain("needs a verified banking workflow");

        // Paying a bill moves money, so it is gated on confirmation as well as verification.
        String confirmationPrompt = mockMvc.perform(post("/api/v1/ai/sessions/ai_bill_1001/secure-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "otpCode": "654321"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(confirmationPrompt).contains("Should I go ahead?");

        String body = mockMvc.perform(post("/api/v1/ai/sessions/ai_bill_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Yes, go ahead"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"toolName\":\"bill_payment\"")
                .contains("Paid");
    }

    @Test
    void aiOrchestratorRoutesVerifiedCardBlock() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "ai_card_1001",
                                  "callerPhoneNumber": "+15550001111"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/sessions/ai_card_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Please block my lost card"
                                }
                                """))
                .andExpect(status().isOk());

        // Blocking a card is a consequential action, so once the customer is verified the agent
        // asks for explicit confirmation before it executes anything.
        String confirmationPrompt = mockMvc.perform(post("/api/v1/ai/sessions/ai_card_1001/secure-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "otpCode": "654321"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(confirmationPrompt)
                .contains("Should I go ahead?")
                .doesNotContain("has been blocked");

        String body = mockMvc.perform(post("/api/v1/ai/sessions/ai_card_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Yes, go ahead"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"intent\":\"CARD_BLOCK\"")
                .contains("\"toolName\":\"block_card\"")
                .contains("has been blocked");
    }

    @Test
    void aiOrchestratorRoutesVerifiedLoanEmiInquiry() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "ai_loan_1001",
                                  "callerPhoneNumber": "+15550002222"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/sessions/ai_loan_1001/turns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "What is my home loan EMI due date?"
                                }
                                """))
                .andExpect(status().isOk());

        String body = mockMvc.perform(post("/api/v1/ai/sessions/ai_loan_1001/secure-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "otpCode": "654321"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"intent\":\"LOAN_STATUS\"")
                .contains("\"toolName\":\"loan_emi_inquiry\"")
                .contains("42150.00")
                .contains("2026-08-05");
    }
}
