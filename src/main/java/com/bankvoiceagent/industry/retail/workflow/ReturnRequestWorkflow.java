package com.bankvoiceagent.industry.retail.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.retail.RetailOrder;
import com.bankvoiceagent.industry.retail.RetailOrderClient;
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
 * Opens a return against a delivered order.
 *
 * <p>Refuses on two grounds, both checked before anything is created: an order that has not arrived
 * cannot be returned, and a closed return window is a commercial decision a person should make —
 * exceptions to it are common and are not the agent's to grant.
 */
@Component
public class ReturnRequestWorkflow implements LifecycleWorkflow {

    static final String SLOT_ORDER_REFERENCE = "order_reference";
    static final String SLOT_REASON = "return_reason";

    private final RetailOrderClient orderClient;

    public ReturnRequestWorkflow(RetailOrderClient orderClient) {
        this.orderClient = orderClient;
    }

    @Override
    public String workflowKey() {
        return "return_request";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.RETAIL;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_ORDER_REFERENCE, SLOT_REASON);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return true;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<RetailOrder> order = order(context);
        if (order.isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find that order. Let me connect you with someone who can help.",
                    WorkflowPhase.LOOKUP));
        }
        RetailOrder found = order.get();

        if (!found.fulfillmentStatus().shipped()) {
            return Optional.of(WorkflowResult.rejected(
                    "That order has not arrived yet, so there is nothing to return. "
                            + "If you would like to cancel it instead, I can put you through."));
        }
        if (!found.returnWindowOpen()) {
            return Optional.of(WorkflowResult.handedOff(
                    "That order is outside the return window, so it needs someone to review it. "
                            + "I am connecting you now.",
                    WorkflowPhase.LOOKUP));
        }
        return Optional.empty();
    }

    @Override
    public String confirmationPrompt(WorkflowContext context) {
        return "Just to confirm: you would like to return order "
                + context.requireSlot(SLOT_ORDER_REFERENCE) + ". Shall I start that?";
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        String reference = orderClient.requestReturn(
                context.tenantId(),
                context.requireSlot(SLOT_ORDER_REFERENCE),
                context.requireSlot(SLOT_REASON));
        return WorkflowResult.completed(
                "I have started your return. Your reference is " + reference
                        + ", and the return label will be emailed to you.",
                reference,
                Map.of("returnOpened", "true"));
    }

    @Override
    public String promptForSlot(String slotName) {
        return SLOT_ORDER_REFERENCE.equals(slotName)
                ? "Which order would you like to return?"
                : "What is the reason for the return?";
    }

    private Optional<RetailOrder> order(WorkflowContext context) {
        return orderClient.findOrder(
                context.tenantId(), context.customerReference(), context.requireSlot(SLOT_ORDER_REFERENCE));
    }
}
