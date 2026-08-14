package com.bankvoiceagent.workflow;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.tools.ToolAuthLevel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Runs a {@link LifecycleWorkflow} through the phases in order and writes the audit record.
 *
 * <p>Every ordering guarantee lives here rather than in the workflows:
 * <ul>
 *   <li>Missing input is asked for before anything else happens.</li>
 *   <li>Identity is proven before lookup or action — never after.</li>
 *   <li>Validation runs before any external system is touched, so a typo does not become a
 *       provider call.</li>
 *   <li>Confirmation is obtained before {@link LifecycleWorkflow#act}, never assumed.</li>
 *   <li>An audit event is emitted for every terminal outcome, including rejections and handoffs,
 *       because the runs that did <em>not</em> complete are the ones a reviewer needs most.</li>
 *   <li>An exception from a workflow becomes a handoff, not a stack trace at the customer.</li>
 * </ul>
 */
@Service
public class WorkflowExecutor {

    private static final Logger log = LoggerFactory.getLogger(WorkflowExecutor.class);

    private final EventPublisher eventPublisher;

    public WorkflowExecutor(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public WorkflowResult run(LifecycleWorkflow workflow, WorkflowContext context) {
        try {
            WorkflowResult result = execute(workflow, context);
            audit(workflow, context, result);
            return result;
        } catch (RuntimeException exception) {
            log.warn("Workflow {} failed for tenant {}", workflow.workflowKey(), context.tenantId(), exception);
            WorkflowResult handoff = WorkflowResult.handedOff(
                    "I could not complete that. I will connect you with a specialist.",
                    WorkflowPhase.ACTION
            );
            audit(workflow, context, handoff);
            return handoff;
        }
    }

    private WorkflowResult execute(LifecycleWorkflow workflow, WorkflowContext context) {
        // INTAKE
        List<String> missing = new ArrayList<>();
        for (String slot : workflow.requiredSlots()) {
            if (context.slot(slot).isEmpty()) {
                missing.add(slot);
            }
        }
        if (!missing.isEmpty()) {
            return WorkflowResult.needsInput(workflow.promptForSlot(missing.get(0)), missing);
        }

        // IDENTITY
        if (!meetsAuthLevel(workflow.requiredAuthLevel(), context)) {
            return WorkflowResult.needsVerification(
                    "Before I can do that, I need to verify your identity.");
        }

        // VALIDATION — before any external call, so a bad value never reaches a provider.
        List<String> problems = workflow.validate(context);
        if (!problems.isEmpty()) {
            return WorkflowResult.rejected(problems.get(0));
        }

        // LOOKUP — a read-only workflow finishes here.
        Optional<WorkflowResult> lookup = workflow.lookup(context);
        if (lookup.isPresent()) {
            return lookup.get();
        }

        // CONFIRMATION
        if (workflow.requiresConfirmation() && !context.customerConfirmed()) {
            return WorkflowResult.needsConfirmation(workflow.confirmationPrompt(context));
        }

        // ACTION
        return workflow.act(context);
    }

    private boolean meetsAuthLevel(ToolAuthLevel required, WorkflowContext context) {
        return switch (required) {
            case NONE -> true;
            case IDENTIFIED -> context.customerReference() != null && !context.customerReference().isBlank();
            case VERIFIED, STEP_UP -> context.verification() == CustomerVerification.VERIFIED;
        };
    }

    private void audit(LifecycleWorkflow workflow, WorkflowContext context, WorkflowResult result) {
        Map<String, String> payload = new HashMap<>();
        payload.put("workflowKey", workflow.workflowKey());
        payload.put("industry", workflow.industry().slug());
        payload.put("status", result.status().name());
        payload.put("phase", result.phaseReached().name());
        if (context.sessionId() != null) {
            payload.put("sessionId", context.sessionId());
        }
        if (result.reference() != null) {
            payload.put("reference", result.reference());
        }
        // Slot values are deliberately excluded: they are customer input and belong in the session
        // store, not fanned out to every audit consumer.
        eventPublisher.publish(DomainEvent.forTenant(
                "WorkflowRunCompleted",
                workflow.workflowKey(),
                context.tenantId(),
                Map.copyOf(payload)
        ));
    }
}
