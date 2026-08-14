package com.bankvoiceagent.service;

import com.bankvoiceagent.balance.BalanceInquiryRequest;
import com.bankvoiceagent.balance.BalanceInquiryResponse;
import com.bankvoiceagent.balance.BalanceInquiryWorkflowService;
import com.bankvoiceagent.billpay.BillPaymentRequest;
import com.bankvoiceagent.billpay.BillPaymentResponse;
import com.bankvoiceagent.billpay.BillPaymentWorkflowService;
import com.bankvoiceagent.billpay.BillerCategory;
import com.bankvoiceagent.card.CardBlockRequest;
import com.bankvoiceagent.card.CardBlockResponse;
import com.bankvoiceagent.card.CardBlockWorkflowService;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import com.bankvoiceagent.tools.ToolAuthorizationDecision;
import com.bankvoiceagent.tools.ToolAuthorizationService;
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
    private final BillPaymentWorkflowService billPaymentWorkflowService;
    private final ToolAuthorizationService toolAuthorizationService;
    private final TenantOnboardingService tenantOnboardingService;
    private final ObjectMapper objectMapper;

    public WorkflowToolRouter(
            CardBlockWorkflowService cardBlockWorkflowService,
            BalanceInquiryWorkflowService balanceInquiryWorkflowService,
            LoanEmiInquiryWorkflowService loanEmiInquiryWorkflowService,
            BillPaymentWorkflowService billPaymentWorkflowService,
            ToolAuthorizationService toolAuthorizationService,
            TenantOnboardingService tenantOnboardingService,
            ObjectMapper objectMapper
    ) {
        this.cardBlockWorkflowService = cardBlockWorkflowService;
        this.balanceInquiryWorkflowService = balanceInquiryWorkflowService;
        this.loanEmiInquiryWorkflowService = loanEmiInquiryWorkflowService;
        this.billPaymentWorkflowService = billPaymentWorkflowService;
        this.toolAuthorizationService = toolAuthorizationService;
        this.tenantOnboardingService = tenantOnboardingService;
        this.objectMapper = objectMapper;
    }

    public ToolCallResult route(CallSession session, CallIntent intent, String redactedUtterance) {
        String authenticationSessionId = session.getAuthenticationSessionId();
        if (authenticationSessionId == null || authenticationSessionId.isBlank()) {
            return ToolCallResult.notExecuted("Verification is required before routing this workflow.");
        }

        // Every privileged action passes the registry gate before any adapter is touched.
        String toolName = toolNameFor(intent);
        if (toolName != null) {
            ToolAuthorizationDecision decision = toolAuthorizationService.authorize(
                    toolName,
                    session,
                    industryForSession(session),
                    session.isPendingActionConfirmed()
            );
            if (!decision.allowed()) {
                return ToolCallResult.notExecuted(decision.denialReason());
            }
            if (decision.confirmationRequired()) {
                return ToolCallResult.confirmationRequired(toolName, confirmationPrompt(toolName));
            }
        }

        return switch (intent) {
            case CARD_BLOCK -> blockCard(session, authenticationSessionId, redactedUtterance);
            case BALANCE_INQUIRY -> inquireBalance(session, authenticationSessionId, redactedUtterance);
            case LOAN_STATUS -> inquireLoan(session, authenticationSessionId, redactedUtterance);
            case BILL_PAYMENT -> payBill(session, authenticationSessionId, redactedUtterance);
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

    /** Maps a classified intent to the registered tool that fulfils it, or null for non-tool intents. */
    private String toolNameFor(CallIntent intent) {
        return switch (intent) {
            case CARD_BLOCK -> "block_card";
            case BALANCE_INQUIRY -> "balance_inquiry";
            case LOAN_STATUS -> "loan_emi_inquiry";
            case BILL_PAYMENT -> "bill_payment";
            default -> null;
        };
    }

    /**
     * Industry the session's tenant is configured for, which decides which tools are on offer.
     * The browser demo tenant is not an onboarded tenant record, so it resolves to financial
     * services — the vertical the banking demo workflows belong to.
     */
    private IndustryType industryForSession(CallSession session) {
        String tenantId = session.getTenantId();
        if (tenantId == null || tenantId.isBlank() || CallSession.DEFAULT_TENANT_ID.equals(tenantId)) {
            return IndustryType.FINANCIAL_SERVICES;
        }
        try {
            return tenantOnboardingService.requireActive(tenantId).getIndustry();
        } catch (RuntimeException exception) {
            return IndustryType.FINANCIAL_SERVICES;
        }
    }

    private String confirmationPrompt(String toolName) {
        return switch (toolName) {
            case "block_card" -> "Just to confirm: you want me to block your card. Should I go ahead?";
            case "bill_payment" -> "Just to confirm: you want me to pay this bill now. Should I go ahead?";
            default -> "Just to confirm: should I go ahead with this?";
        };
    }

    private ToolCallResult payBill(
            CallSession session,
            String authenticationSessionId,
            String redactedUtterance
    ) {
        String utterance = fieldOrFallback(redactedUtterance, "utterance", redactedUtterance);
        BillPaymentResponse response = billPaymentWorkflowService.payBill(new BillPaymentRequest(
                session.getCustomerId(),
                authenticationSessionId,
                session.getSessionId(),
                billerCategory(utterance).name(),
                fieldOrFallback(redactedUtterance, "consumer_reference", null)
        ));
        return new ToolCallResult(
                "bill_payment",
                true,
                response.status().name().equals("PAID"),
                response.caseId(),
                response.message(),
                Map.of(
                        "caseId", response.caseId(),
                        "status", response.status().name(),
                        "category", response.category().name(),
                        "billerName", valueOrBlank(response.billerName()),
                        "amount", response.amount() == null ? "" : response.amount().toString(),
                        "currency", valueOrBlank(response.currency()),
                        "paymentReference", valueOrBlank(response.paymentReference())
                )
        );
    }

    private BillerCategory billerCategory(String redactedUtterance) {
        String text = normalize(redactedUtterance);
        if (text.contains("electricity") || text.contains("power")) {
            return BillerCategory.ELECTRICITY;
        }
        if (text.contains("water")) {
            return BillerCategory.WATER;
        }
        if (text.contains("cylinder") || text.contains("lpg")) {
            return BillerCategory.LPG_CYLINDER;
        }
        if (text.contains("piped gas") || text.contains("gas")) {
            return BillerCategory.PIPED_GAS;
        }
        if (text.contains("broadband") || text.contains("landline") || text.contains("internet")) {
            return BillerCategory.BROADBAND_LANDLINE;
        }
        if (text.contains("fastag")) {
            return BillerCategory.FASTAG;
        }
        if (text.contains("dth") || text.contains("streaming") || text.contains("subscription")) {
            return BillerCategory.DTH_SUBSCRIPTION;
        }
        if (text.contains("recharge") || text.contains("prepaid") || text.contains("postpaid") || text.contains("mobile")) {
            return BillerCategory.MOBILE_RECHARGE;
        }
        if (text.contains("municipal") || text.contains("property tax")) {
            return BillerCategory.MUNICIPAL_TAX;
        }
        if (text.contains("credit card")) {
            return BillerCategory.CREDIT_CARD_BILL;
        }
        if (text.contains("insurance") || text.contains("premium")) {
            return BillerCategory.INSURANCE_PREMIUM;
        }
        if (text.contains("tuition") || text.contains("school fee") || text.contains("college fee")) {
            return BillerCategory.EDUCATION_FEE;
        }
        if (text.contains("rent") || text.contains("maintenance")) {
            return BillerCategory.RENT;
        }
        if (text.contains("loan")) {
            return BillerCategory.LOAN_REPAYMENT;
        }
        return BillerCategory.ELECTRICITY;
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
