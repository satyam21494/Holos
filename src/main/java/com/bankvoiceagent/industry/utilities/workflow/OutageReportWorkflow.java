package com.bankvoiceagent.industry.utilities.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.bankvoiceagent.industry.utilities.UtilityAccountClient;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowPhase;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Customer reports that their supply is off.
 *
 * <p>Two decisions differ from the other workflows, both because of what an outage is.
 *
 * <p>It requires no confirmation step. During an outage the customer is standing in the dark and
 * often on a phone with limited battery; making them agree twice to report a fault adds friction to
 * an urgent, entirely reversible action. Reporting an outage that turns out to be a single tripped
 * breaker costs the utility a dispatch check — under-reporting a real one costs far more.
 *
 * <p>It only requires an identified caller for the same reason
 * {@link OutageStatusWorkflow} does: during a widespread outage, callers arrive faster than step-up
 * verification can serve them.
 *
 * <p>A gas leak, downed line, or other hazard is <em>not</em> this workflow. Those are caught
 * upstream by the safety short-circuit and never reach a workflow at all.
 */
@Component
public class OutageReportWorkflow implements LifecycleWorkflow {

    static final String SLOT_DESCRIPTION = "outage_description";

    private final UtilityAccountClient utilityAccountClient;

    public OutageReportWorkflow(UtilityAccountClient utilityAccountClient) {
        this.utilityAccountClient = utilityAccountClient;
    }

    @Override
    public String workflowKey() {
        return "outage_report";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.UTILITIES;
    }

    @Override
    public Optional<CallIntent> servesIntent() {
        return Optional.of(CallIntent.OUTAGE_REPORT);
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_DESCRIPTION);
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
    public WorkflowResult act(WorkflowContext context) {
        Optional<UtilityAccount> account = utilityAccountClient.findAccount(
                context.tenantId(), context.customerReference());
        if (account.isEmpty()) {
            return WorkflowResult.handedOff(
                    "I could not match your service address, so I will connect you with a specialist "
                            + "who can log this straight away.",
                    WorkflowPhase.ACTION);
        }

        String existing = existingCaseReference(context, account.get());
        if (existing != null) {
            // Do not raise a duplicate case; tell them what is already happening.
            return WorkflowResult.completed(
                    "An outage is already reported at your address and a crew is assigned. "
                            + "Your reference is " + existing + ".",
                    existing,
                    Map.of("outage", "already_reported"));
        }

        String reference = utilityAccountClient.reportOutage(
                context.tenantId(),
                account.get().serviceAddressReference(),
                context.requireSlot(SLOT_DESCRIPTION));

        return WorkflowResult.completed(
                "Thank you, I have reported the outage at your address. Your reference is "
                        + reference + ". If you smell gas or see a damaged wire, hang up and call "
                        + "your emergency number immediately.",
                reference,
                Map.of("outage", "reported"));
    }

    @Override
    public String promptForSlot(String slotName) {
        return "Can you tell me what you are seeing? For example, is the power off completely?";
    }

    private String existingCaseReference(WorkflowContext context, UtilityAccount account) {
        var status = utilityAccountClient.outageStatus(context.tenantId(), account.serviceAddressReference());
        return status.known() ? status.caseReference() : null;
    }
}
