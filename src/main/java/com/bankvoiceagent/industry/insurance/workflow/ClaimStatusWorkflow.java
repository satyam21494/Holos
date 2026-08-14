package com.bankvoiceagent.industry.insurance.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.insurance.ClaimStatus;
import com.bankvoiceagent.industry.insurance.ClaimsClient;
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
 * "Where is my claim?" — read-only, finishes at LOOKUP.
 *
 * <p>Speaks the provider's own stage label back rather than paraphrasing it. A claim stage is a
 * contractual position, and rewording "UNDER_REVIEW" into something friendlier risks implying an
 * outcome the insurer has not reached.
 */
@Component
public class ClaimStatusWorkflow implements LifecycleWorkflow {

    static final String SLOT_CLAIM_REFERENCE = "claim_reference";

    private final ClaimsClient claimsClient;

    public ClaimStatusWorkflow(ClaimsClient claimsClient) {
        this.claimsClient = claimsClient;
    }

    @Override
    public String workflowKey() {
        return "claim_status";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.INSURANCE;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_CLAIM_REFERENCE);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<ClaimStatus> status = claimsClient.claimStatus(
                context.tenantId(), context.requireSlot(SLOT_CLAIM_REFERENCE));

        if (status.isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find a claim with that reference. Let me connect you with a specialist.",
                    WorkflowPhase.LOOKUP));
        }

        ClaimStatus claim = status.get();
        String adjuster = claim.adjusterAssigned()
                ? " A claims handler is assigned and will contact you."
                : " A claims handler has not been assigned yet.";

        return Optional.of(WorkflowResult.completed(
                "Your claim " + claim.claimReference() + " is at stage " + claim.stage()
                        + ", last updated " + claim.updatedOn() + "." + adjuster,
                claim.claimReference(),
                Map.of("stage", claim.stage())
        ));
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        throw new IllegalStateException("claim_status performs no action");
    }

    @Override
    public String promptForSlot(String slotName) {
        return "What is your claim reference?";
    }
}
