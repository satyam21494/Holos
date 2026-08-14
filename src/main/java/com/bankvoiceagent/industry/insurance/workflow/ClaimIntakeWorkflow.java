package com.bankvoiceagent.industry.insurance.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.insurance.ClaimsClient;
import com.bankvoiceagent.industry.insurance.PolicySummary;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowPhase;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * First notice of loss: the customer reports that something has happened.
 *
 * <p>Two judgements shape this one.
 *
 * <p><b>It takes the notice even when cover looks lapsed.</b> Whether a policy responds to a loss is
 * a coverage decision, and refusing to record the notice would leave the customer with nothing —
 * including no record of when they reported it, which can itself matter to the outcome. The notice
 * is filed and the conversation goes to a person who can explain the position.
 *
 * <p><b>Anything with injury goes straight to a human.</b> An injury claim needs a person from the
 * first minute, and the caller may be distressed or still at the scene.
 */
@Component
public class ClaimIntakeWorkflow implements LifecycleWorkflow {

    static final String SLOT_LOSS_TYPE = "loss_type";
    static final String SLOT_DESCRIPTION = "loss_description";

    private static final List<String> INJURY_TERMS = List.of(
            "injur", "hurt", "hospital", "ambulance", "bleeding", "unconscious", "broken bone");

    private final ClaimsClient claimsClient;

    public ClaimIntakeWorkflow(ClaimsClient claimsClient) {
        this.claimsClient = claimsClient;
    }

    @Override
    public String workflowKey() {
        return "claim_intake";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.INSURANCE;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_LOSS_TYPE, SLOT_DESCRIPTION);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        // Filing a notice is the customer's own report; making them agree twice adds friction to
        // something they have already chosen to do, often while shaken.
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        if (mentionsInjury(context)) {
            return Optional.of(WorkflowResult.handedOff(
                    "Because someone may be hurt, I am connecting you with a claims specialist "
                            + "straight away. Please stay on the line.",
                    WorkflowPhase.LOOKUP));
        }
        if (claimsClient.findPolicy(context.tenantId(), context.customerReference()).isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find your policy. Let me connect you with a claims specialist.",
                    WorkflowPhase.LOOKUP));
        }
        return Optional.empty();
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        PolicySummary policy = claimsClient
                .findPolicy(context.tenantId(), context.customerReference())
                .orElseThrow();

        String reference = claimsClient.fileNotice(
                context.tenantId(),
                policy.policyId(),
                context.requireSlot(SLOT_LOSS_TYPE),
                context.requireSlot(SLOT_DESCRIPTION));

        if (!policy.active()) {
            // Record it regardless, then let a person explain the coverage position.
            return new WorkflowResult(
                    com.bankvoiceagent.workflow.WorkflowStatus.HANDED_OFF,
                    WorkflowPhase.ACTION,
                    "I have recorded your claim with reference " + reference
                            + ". There is a question about your cover for this date, so I am "
                            + "connecting you with a specialist who can explain where you stand.",
                    List.of(),
                    reference,
                    Map.of("policyActive", "false")
            );
        }

        return WorkflowResult.completed(
                "I have recorded your claim. Your reference is " + reference
                        + ". A claims handler will be in touch.",
                reference,
                Map.of("policyActive", "true")
        );
    }

    @Override
    public String promptForSlot(String slotName) {
        return SLOT_LOSS_TYPE.equals(slotName)
                ? "What kind of incident are you reporting?"
                : "Can you tell me briefly what happened?";
    }

    private boolean mentionsInjury(WorkflowContext context) {
        String text = (context.slot(SLOT_DESCRIPTION).orElse("") + " "
                + context.slot(SLOT_LOSS_TYPE).orElse("")).toLowerCase(Locale.ROOT);
        return INJURY_TERMS.stream().anyMatch(text::contains);
    }
}
