package com.bankvoiceagent.industry.utilities.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.utilities.BillStatus;
import com.bankvoiceagent.industry.utilities.UtilityBill;
import com.bankvoiceagent.industry.utilities.UtilityCustomerClient;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import com.bankvoiceagent.tenant.policy.UtilityPolicy;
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
 * "What is my bill?" — the highest-volume call a utility takes, and read-only, so it finishes at
 * LOOKUP and needs the lowest integration bar of any workflow here.
 *
 * <p>Four decisions shape what the customer is told.
 *
 * <p><b>It answers the question they will ask next.</b> A customer told only an amount asks "why is
 * it so high?" So when consumption is materially above the previous period, the comparison is given
 * unprompted rather than waiting to be asked.
 *
 * <p><b>An estimated bill is announced as estimated.</b> A bill raised from an estimated read rather
 * than an actual one is the most common billing complaint, and the customer has a remedy — submitting
 * a real reading — that this agent can actually perform. Saying nothing would leave them arguing
 * about a figure that a meter reading would fix.
 *
 * <p><b>It never negotiates.</b> Stating that a bill is overdue is a fact. Agreeing a payment plan,
 * waiving a late fee, or promising to hold a disconnection are commitments, and go to a person.
 *
 * <p><b>Disconnection is stated plainly but never threatened.</b> Where supply is genuinely at risk
 * the customer is told, and handed to someone who can act on it — because that is the one billing
 * call where being vague causes real harm.
 */
@Component
public class BillEnquiryWorkflow implements LifecycleWorkflow {

    private final UtilityCustomerClient customerClient;
    private final TenantPolicyProvider policyProvider;

    public BillEnquiryWorkflow(UtilityCustomerClient customerClient, TenantPolicyProvider policyProvider) {
        this.customerClient = customerClient;
        this.policyProvider = policyProvider;
    }

    @Override
    public String workflowKey() {
        return "billing_inquiry";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.UTILITIES;
    }

    @Override
    public Optional<CallIntent> servesIntent() {
        return Optional.of(CallIntent.BILL_ENQUIRY);
    }

    @Override
    public List<String> requiredSlots() {
        return List.of();
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        // A balance is account data: nothing less than a verified customer.
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return false;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<UtilityBill> current = customerClient.currentBill(
                context.tenantId(), context.customerReference());

        if (current.isEmpty()) {
            // No bill and "cannot see your bill" are different, but from here they are
            // indistinguishable — so say the honest, cautious thing and hand over.
            return Optional.of(WorkflowResult.handedOff(
                    "I cannot see a current bill on your account. Let me connect you with someone "
                            + "who can check that properly.",
                    WorkflowPhase.LOOKUP));
        }

        UtilityBill bill = current.get();

        if (bill.status() == BillStatus.PAID) {
            return Optional.of(WorkflowResult.completed(
                    "Your last bill of " + amount(bill) + " is paid in full, so there is nothing "
                            + "outstanding. Thank you.",
                    bill.billReference(),
                    Map.of("billStatus", bill.status().name())));
        }

        StringBuilder message = new StringBuilder()
                .append("Your current bill is ").append(amount(bill))
                .append(dueSentence(bill));

        if (bill.estimated()) {
            message.append(" This bill was raised from an estimated reading rather than an actual one. "
                    + "If you give me your current meter reading, it can be corrected.");
        } else {
            usageSentence(bill, policyProvider.utilityPolicyFor(context.tenantId()))
                    .ifPresent(message::append);
        }

        if (bill.status() == BillStatus.DISCONNECTION_PENDING) {
            // Plainly stated, and straight to someone who can actually act on it.
            message.append(" This account is far enough overdue that supply is at risk, so I am "
                    + "connecting you with a specialist now.");
            return Optional.of(WorkflowResult.handedOff(message.toString(), WorkflowPhase.LOOKUP));
        }

        if (bill.status() == BillStatus.OVERDUE) {
            message.append(" If you need more time to pay, I can put you through to someone who can "
                    + "arrange that.");
        }

        return Optional.of(WorkflowResult.completed(
                message.toString(),
                bill.billReference(),
                Map.of("billStatus", bill.status().name(),
                        "estimated", String.valueOf(bill.estimated()))));
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        throw new IllegalStateException("billing_inquiry performs no action");
    }

    @Override
    public String promptForSlot(String slotName) {
        return "Which account are you asking about?";
    }

    private String amount(UtilityBill bill) {
        return bill.amount() + " " + bill.currency();
    }

    private String dueSentence(UtilityBill bill) {
        if (bill.dueOn() == null) {
            return ".";
        }
        return bill.status() == BillStatus.OPEN
                ? ", due on " + bill.dueOn() + "."
                : ", which was due on " + bill.dueOn() + ".";
    }

    /** Given unprompted, because it is the question that always follows the amount. */
    private Optional<String> usageSentence(UtilityBill bill, UtilityPolicy policy) {
        if (bill.consumption() == null || bill.previousConsumption() == null
                || bill.previousConsumption() <= 0) {
            return Optional.empty();
        }
        if (bill.consumption() < bill.previousConsumption() * policy.notableIncreaseRatio()) {
            return Optional.empty();
        }
        return Optional.of(" You used " + bill.consumption() + " units this period against "
                + bill.previousConsumption() + " last period, which is what has moved the amount.");
    }
}
