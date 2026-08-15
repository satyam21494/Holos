package com.bankvoiceagent.industry.utilities.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.utilities.OutageStatus;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.bankvoiceagent.industry.utilities.UtilityAccountClient;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * "Is my power out, and when will it be back?" — read-only, so it finishes at LOOKUP.
 *
 * <p>Only needs the caller identified rather than fully verified: outage status for a service point
 * is not sensitive, and during a real outage callers arrive in volume and often cannot complete an
 * OTP because their phone is the only thing still working. Requiring step-up here would deny people
 * information during exactly the event it exists for.
 */
@Component
public class OutageStatusWorkflow implements LifecycleWorkflow {

    private final UtilityAccountClient utilityAccountClient;

    public OutageStatusWorkflow(UtilityAccountClient utilityAccountClient) {
        this.utilityAccountClient = utilityAccountClient;
    }

    @Override
    public String workflowKey() {
        return "outage_status_by_address";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.UTILITIES;
    }

    @Override
    public Optional<CallIntent> servesIntent() {
        return Optional.of(CallIntent.OUTAGE_STATUS);
    }

    @Override
    public List<String> requiredSlots() {
        return List.of();
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return ToolAuthLevel.IDENTIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<UtilityAccount> account = utilityAccountClient.findAccount(
                context.tenantId(), context.customerReference());
        if (account.isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find your service address. I will connect you with a specialist.",
                    com.bankvoiceagent.workflow.WorkflowPhase.LOOKUP));
        }

        OutageStatus status = utilityAccountClient.outageStatus(
                context.tenantId(), account.get().serviceAddressReference());

        if (!status.known()) {
            return Optional.of(WorkflowResult.completed(
                    "I am not seeing a reported outage at your address. "
                            + "If your power is off, I can report it for you.",
                    null,
                    Map.of("outage", "none")
            ));
        }

        return Optional.of(WorkflowResult.completed(
                status.summary() + restorationSentence(status.estimatedRestore()),
                status.caseReference(),
                Map.of("outage", "known", "caseReference", String.valueOf(status.caseReference()))
        ));
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        // Read-only: the lifecycle finishes at LOOKUP and never reaches here.
        throw new IllegalStateException("outage_status_by_address performs no action");
    }

    @Override
    public String promptForSlot(String slotName) {
        return "Which address are you asking about?";
    }

    /**
     * Deliberately vague when the provider has not committed to an estimate. Inventing a precise
     * time during an outage is worse than admitting there isn't one.
     */
    private String restorationSentence(Instant estimatedRestore) {
        if (estimatedRestore == null) {
            return " We do not have a restoration estimate yet.";
        }
        long hours = Math.max(1, Duration.between(Instant.now(), estimatedRestore).toHours());
        return " The current estimate is about " + hours + (hours == 1 ? " hour." : " hours.");
    }
}
