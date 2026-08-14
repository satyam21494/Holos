package com.bankvoiceagent.tools;

import com.bankvoiceagent.industry.IndustryType;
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
