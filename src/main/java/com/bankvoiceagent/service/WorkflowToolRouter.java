package com.bankvoiceagent.service;

import com.bankvoiceagent.balance.BalanceInquiryRequest;
import com.bankvoiceagent.balance.BalanceInquiryResponse;
import com.bankvoiceagent.balance.BalanceInquiryWorkflowService;
import com.bankvoiceagent.card.CardBlockRequest;
import com.bankvoiceagent.card.CardBlockResponse;
import com.bankvoiceagent.card.CardBlockWorkflowService;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.loan.LoanEmiInquiryRequest;
import com.bankvoiceagent.loan.LoanEmiInquiryResponse;
import com.bankvoiceagent.loan.LoanEmiInquiryWorkflowService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class WorkflowToolRouter {

    private final CardBlockWorkflowService cardBlockWorkflowService;
    private final BalanceInquiryWorkflowService balanceInquiryWorkflowService;
    private final LoanEmiInquiryWorkflowService loanEmiInquiryWorkflowService;
    private final ObjectMapper objectMapper;

    public WorkflowToolRouter(
            CardBlockWorkflowService cardBlockWorkflowService,
            BalanceInquiryWorkflowService balanceInquiryWorkflowService,
            LoanEmiInquiryWorkflowService loanEmiInquiryWorkflowService,
            ObjectMapper objectMapper
    ) {
        this.cardBlockWorkflowService = cardBlockWorkflowService;
        this.balanceInquiryWorkflowService = balanceInquiryWorkflowService;
        this.loanEmiInquiryWorkflowService = loanEmiInquiryWorkflowService;
        this.objectMapper = objectMapper;
    }

    public ToolCallResult route(CallSession session, CallIntent intent, String redactedUtterance) {
        String authenticationSessionId = session.getAuthenticationSessionId();
        if (authenticationSessionId == null || authenticationSessionId.isBlank()) {
            return ToolCallResult.notExecuted("Verification is required before routing this workflow.");
        }

        return switch (intent) {
            case CARD_BLOCK -> blockCard(session, authenticationSessionId, redactedUtterance);
            case BALANCE_INQUIRY -> inquireBalance(session, authenticationSessionId, redactedUtterance);
            case LOAN_STATUS -> inquireLoan(session, authenticationSessionId, redactedUtterance);
            default -> ToolCallResult.notExecuted("No banking workflow tool is mapped for this intent.");
        };
    }

    private ToolCallResult blockCard(
            CallSession session,
            String authenticationSessionId,
            String redactedUtterance
    ) {
        CardBlockResponse response = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                session.getCustomerId(),
                authenticationSessionId,
                session.getSessionId(),
                cardBlockReason(fieldOrFallback(redactedUtterance, "reason", redactedUtterance))
        ));
        return new ToolCallResult(
                "block_card",
                true,
                response.status().name().contains("BLOCKED"),
                response.caseId(),
                "Your card has been blocked. I have created case " + response.caseId() + ".",
                Map.of(
                        "caseId", response.caseId(),
                        "status", response.status().name(),
                        "maskedCardReference", valueOrBlank(response.maskedCardReference())
                )
        );
    }

    private ToolCallResult inquireBalance(
            CallSession session,
            String authenticationSessionId,
            String redactedUtterance
    ) {
        BalanceInquiryResponse response = balanceInquiryWorkflowService.inquire(new BalanceInquiryRequest(
                session.getCustomerId(),
                authenticationSessionId,
                session.getSessionId(),
                accountType(fieldOrFallback(redactedUtterance, "account_type", redactedUtterance))
        ));
        return new ToolCallResult(
                "balance_inquiry",
                true,
                response.status().name().contains("COMPLETED"),
                response.inquiryId(),
                "Your available balance is " + response.availableBalance() + " " + response.currency()
                        + " for account " + response.maskedAccountNumber() + ".",
                Map.of(
                        "inquiryId", response.inquiryId(),
                        "status", response.status().name(),
                        "accountType", response.accountType(),
                        "maskedAccountNumber", valueOrBlank(response.maskedAccountNumber()),
                        "availableBalance", response.availableBalance(),
                        "currency", response.currency()
                )
        );
    }

    private ToolCallResult inquireLoan(
            CallSession session,
            String authenticationSessionId,
            String redactedUtterance
    ) {
        LoanEmiInquiryResponse response = loanEmiInquiryWorkflowService.inquire(new LoanEmiInquiryRequest(
                session.getCustomerId(),
                authenticationSessionId,
                session.getSessionId(),
                loanType(fieldOrFallback(redactedUtterance, "loan_type", redactedUtterance))
        ));
        return new ToolCallResult(
                "loan_emi_inquiry",
                true,
                response.status().name().contains("COMPLETED"),
                response.inquiryId(),
                "Your next EMI is " + response.nextEmiAmount() + " " + response.currency()
                        + ", due on " + response.nextDueDate() + ".",
                Map.of(
                        "inquiryId", response.inquiryId(),
                        "status", response.status().name(),
                        "loanType", response.loanType(),
                        "maskedLoanAccountNumber", valueOrBlank(response.maskedLoanAccountNumber()),
                        "nextEmiAmount", response.nextEmiAmount(),
                        "nextDueDate", response.nextDueDate().toString(),
                        "currency", response.currency()
                )
        );
    }

    private String accountType(String redactedUtterance) {
        String text = normalize(redactedUtterance);
        if (text.contains("current")) {
            return "current";
        }
        return "savings";
    }

    private String loanType(String redactedUtterance) {
        String text = normalize(redactedUtterance);
        if (text.contains("car") || text.contains("auto")) {
            return "auto";
        }
        if (text.contains("personal")) {
            return "personal";
        }
        return "home";
    }

    private String cardBlockReason(String redactedUtterance) {
        String reason = redactedUtterance == null || redactedUtterance.isBlank()
                ? "Voice agent customer request"
                : redactedUtterance;
        return reason.length() > 260 ? reason.substring(0, 260) : reason;
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private String fieldOrFallback(String value, String fieldName, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            JsonNode json = objectMapper.readTree(value);
            String fieldValue = json.path(fieldName).asText("");
            return fieldValue.isBlank() ? fallback : fieldValue;
        } catch (JsonProcessingException ex) {
            return fallback;
        }
    }

    private String valueOrBlank(String value) {
        return value == null ? "" : value;
    }
}
