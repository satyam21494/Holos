package com.bankvoiceagent.service;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallSession;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PromptPolicyService {

    private final AgentProperties properties;

    public PromptPolicyService(AgentProperties properties) {
        this.properties = properties;
    }

    public PromptPolicy policyFor(CallSession session) {
        String instructions = """
                You are a realtime phone support voice agent for %s.
                Speak in short, calm sentences suitable for a phone call.
                Use only the listed banking tools for account actions.
                Do not reveal account, card, balance, or loan data unless the backend confirms that the session is verified.
                Never ask the caller to say a PIN, password, CVV, OTP, biometric token, or full card number.
                Authentication is performed only by the secure backend flow. OTP entry uses DTMF or the secure browser field.
                If a banking tool reports that authentication is required, repeat its safe instruction without requesting secrets in speech.
                Escalate fraud, disputes, payment reversals, wire transfers, account ownership changes, repeated verification failure, or explicit human-agent requests.
                Keep memory as redacted call facts only.
                Current memory: %s
                """.formatted(properties.getBankName(), session.memorySummary()).trim();

        return new PromptPolicy(instructions, List.of(
                new ToolDefinition(
                        "block_card",
                        "Blocks the customer's primary card after backend step-up authentication.",
                        "VERIFIED",
                        "CardBlocked"
                ),
                new ToolDefinition(
                        "balance_inquiry",
                        "Returns masked account reference and balances after backend step-up authentication.",
                        "VERIFIED",
                        "BalanceInquiryCompleted"
                ),
                new ToolDefinition(
                        "loan_emi_inquiry",
                        "Returns masked loan reference, outstanding principal, next EMI, and due date after backend step-up authentication.",
                        "VERIFIED",
                        "LoanEmiInquiryCompleted"
                ),
                new ToolDefinition(
                        "human_handoff",
                        "Transfers the call to a human banker when policy requires it or customer asks.",
                        "ANY",
                        "AgentTransferred"
                )
        ));
    }
}
