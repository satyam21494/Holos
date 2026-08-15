package com.bankvoiceagent.industry.retail.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.retail.FinancialStatus;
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
 * "Where is my order?" — read-only, finishes at LOOKUP.
 *
 * <p>Shopify models payment and fulfilment as two independent statuses, and keeping them separate
 * matters on a voice call: a customer asking where their order is means fulfilment, but an order
 * stuck on PENDING payment is not late — it has not started, and telling them "it is on its way"
 * would be wrong.
 */
@Component
public class OrderStatusWorkflow implements LifecycleWorkflow {

    static final String SLOT_ORDER_REFERENCE = "order_reference";

    private final RetailOrderClient orderClient;

    public OrderStatusWorkflow(RetailOrderClient orderClient) {
        this.orderClient = orderClient;
    }

    @Override
    public String workflowKey() {
        return "order_status";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.RETAIL;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_ORDER_REFERENCE);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        // An order reference alone is guessable, so tie the lookup to an identified customer.
        return ToolAuthLevel.IDENTIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<RetailOrder> order = orderClient.findOrder(
                context.tenantId(), context.customerReference(), context.requireSlot(SLOT_ORDER_REFERENCE));

        if (order.isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find that order on your account. Let me connect you with someone who can look.",
                    WorkflowPhase.LOOKUP));
        }

        RetailOrder found = order.get();

        if (found.financialStatus() == FinancialStatus.PENDING) {
            // Not late — not started. Saying "on its way" here would be false.
            return Optional.of(WorkflowResult.completed(
                    "That order is waiting on payment to clear, so it has not shipped yet.",
                    found.orderReference(),
                    Map.of("financialStatus", found.financialStatus().name())));
        }

        String message = found.fulfillmentStatus().shipped()
                ? "That order has shipped" + tracking(found) + "."
                : "That order is being prepared and is expected by " + found.estimatedDelivery() + ".";

        return Optional.of(WorkflowResult.completed(
                message,
                found.orderReference(),
                Map.of("fulfillmentStatus", found.fulfillmentStatus().name())));
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        throw new IllegalStateException("order_status performs no action");
    }

    @Override
    public String promptForSlot(String slotName) {
        return "What is your order number?";
    }

    private String tracking(RetailOrder order) {
        return order.trackingReference() == null
                ? ""
                : ", and the tracking reference is " + order.trackingReference();
    }
}
