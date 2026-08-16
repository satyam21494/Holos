package com.holos.tools;

import com.holos.industry.IndustryType;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Allowlist of tools the orchestrator may invoke. A tool that is not declared here cannot be
 * called, no matter what a model proposes.
 *
 * <p>Only tools with real implementations are registered. Intake-only workflow keys are deliberately
 * absent: registering them would imply the platform can complete actions it cannot yet perform.
 */
@Component
public class ToolRegistry {

    private final Map<String, RegisteredTool> tools = new LinkedHashMap<>();

    @PostConstruct
    void registerBuiltInTools() {
        register(new RegisteredTool(
                "balance_inquiry",
                "Read the customer's account balance.",
                Set.of(IndustryType.FINANCIAL_SERVICES),
                "balance_inquiry",
                ToolAuthLevel.VERIFIED,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.READ_ONLY,
                false,
                Duration.ofSeconds(5),
                3,
                "BalanceInquiryCompleted",
                true
        ));
        register(new RegisteredTool(
                "loan_emi_inquiry",
                "Read the customer's loan and next EMI position.",
                Set.of(IndustryType.FINANCIAL_SERVICES),
                "loan_emi_inquiry",
                ToolAuthLevel.VERIFIED,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.READ_ONLY,
                false,
                Duration.ofSeconds(5),
                3,
                "LoanEmiInquiryCompleted",
                true
        ));
        register(new RegisteredTool(
                "block_card",
                "Block the customer's primary card.",
                Set.of(IndustryType.FINANCIAL_SERVICES),
                "card_block",
                ToolAuthLevel.VERIFIED,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.IDEMPOTENT_KEYED,
                true,
                Duration.ofSeconds(5),
                2,
                "CardBlocked",
                true
        ));
        register(new RegisteredTool(
                "bill_payment",
                "Pay a utility, telecom, or card bill on the customer's behalf.",
                Set.of(
                        IndustryType.FINANCIAL_SERVICES,
                        IndustryType.UTILITIES,
                        IndustryType.TELECOM
                ),
                "bill_payment",
                // Moving money is the most consequential action the platform performs.
                ToolAuthLevel.STEP_UP,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.NON_IDEMPOTENT,
                true,
                Duration.ofSeconds(10),
                1,
                "BillPaid",
                true
        ));
        registerPresetTools();
    }

    /**
     * Preset call-control tools, offered to every industry (empty {@code industries}) rather than
     * a banking-specific set: sending an SMS, transferring to a human, ending the call, and playing
     * DTMF tones are actions any vertical's agent may need, not a financial-services concern.
     *
     * <p>All four are state-changing (they affect a live call or send a real message), which is why
     * each requires at least {@link ToolAuthLevel#IDENTIFIED} — {@code RegisteredTool}'s own
     * constructor invariant would reject {@code NONE} for a non-{@code READ_ONLY} tool, and that is
     * the right call here too: an unidentified caller should not be able to make the agent text an
     * arbitrary number or dial a transfer on its behalf.
     */
    private void registerPresetTools() {
        register(new RegisteredTool(
                "send_sms",
                "Send an SMS to the customer.",
                Set.of(),
                null,
                ToolAuthLevel.IDENTIFIED,
                ToolPiiClass.CONTACT,
                ToolIdempotency.NON_IDEMPOTENT,
                false,
                Duration.ofSeconds(5),
                1,
                "SmsSent",
                false
        ));
        register(new RegisteredTool(
                "warm_transfer",
                "Transfer the call to a human agent.",
                Set.of(),
                null,
                ToolAuthLevel.IDENTIFIED,
                ToolPiiClass.NONE,
                ToolIdempotency.NON_IDEMPOTENT,
                false,
                Duration.ofSeconds(10),
                1,
                "WarmTransferInitiated",
                true
        ));
        register(new RegisteredTool(
                "end_call",
                "End the call.",
                Set.of(),
                null,
                ToolAuthLevel.IDENTIFIED,
                ToolPiiClass.NONE,
                ToolIdempotency.NON_IDEMPOTENT,
                // Irreversible and immediately consequential to the customer, unlike the read-mostly
                // preset tools alongside it — worth a confirmation the same way block_card is.
                true,
                Duration.ofSeconds(2),
                1,
                "CallEnded",
                false
        ));
        register(new RegisteredTool(
                "send_dtmf",
                "Play DTMF tones into the call, e.g. to navigate a third-party IVR after a transfer.",
                Set.of(),
                null,
                ToolAuthLevel.IDENTIFIED,
                ToolPiiClass.NONE,
                ToolIdempotency.NON_IDEMPOTENT,
                false,
                Duration.ofSeconds(5),
                1,
                "DtmfInjected",
                false
        ));
    }

    private void register(RegisteredTool tool) {
        RegisteredTool previous = tools.put(tool.name(), tool);
        if (previous != null) {
            throw new IllegalStateException("Duplicate tool registration: " + tool.name());
        }
    }

    public Optional<RegisteredTool> find(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public RegisteredTool require(String name) {
        return find(name).orElseThrow(() ->
                new ToolNotRegisteredException("Tool is not registered: " + name));
    }

    public List<RegisteredTool> forIndustry(IndustryType industry) {
        return tools.values().stream()
                .filter(tool -> tool.availableTo(industry))
                .sorted(Comparator.comparing(RegisteredTool::name))
                .toList();
    }

    public List<RegisteredTool> all() {
        return tools.values().stream()
                .sorted(Comparator.comparing(RegisteredTool::name))
                .toList();
    }
}
