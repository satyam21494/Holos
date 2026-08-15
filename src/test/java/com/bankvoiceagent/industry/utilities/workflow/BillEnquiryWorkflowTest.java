package com.bankvoiceagent.industry.utilities.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.industry.utilities.MockUtilityAccountClient;
import com.bankvoiceagent.tenant.policy.TenantPolicyProperties;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowExecutor;
import com.bankvoiceagent.workflow.WorkflowResult;
import com.bankvoiceagent.workflow.WorkflowStatus;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BillEnquiryWorkflowTest {

    private BillEnquiryWorkflow workflow;
    private WorkflowExecutor executor;

    @BeforeEach
    void setUp() {
        workflow = new BillEnquiryWorkflow(new MockUtilityAccountClient(),
                new TenantPolicyProvider(new TenantPolicyProperties()));
        executor = new WorkflowExecutor(event -> { });
    }

    @Test
    void statesTheAmountAndDueDate() {
        WorkflowResult result = enquire("cust-1001");

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(result.spokenMessage()).contains("1640.00 INR").contains("due on");
    }

    @Test
    void requiresAVerifiedCustomerBecauseABalanceIsAccountData() {
        WorkflowResult result = executor.run(workflow,
                new WorkflowContext("metro-power", "call-1", "cust-1001",
                        CustomerVerification.PHONE_MATCHED, false, Map.of()));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
    }

    @Test
    void saysNothingIsOutstandingWhenTheBillIsPaid() {
        assertThat(enquire("cust-paid-1").spokenMessage())
                .contains("paid in full")
                .doesNotContain("due on");
    }

    @Test
    void announcesAnEstimatedBillAndOffersTheRemedy() {
        // The most common billing complaint, and one this agent can actually fix.
        WorkflowResult result = enquire("cust-estimated-1");

        assertThat(result.spokenMessage())
                .contains("estimated reading")
                .contains("meter reading");
    }

    @Test
    void explainsAHighBillWithoutBeingAsked() {
        // The question that always follows the amount.
        assertThat(enquire("cust-highusage-1").spokenMessage())
                .contains("640").contains("200").contains("moved the amount");
    }

    @Test
    void doesNotVolunteerAUsageComparisonWhenConsumptionIsNormal() {
        assertThat(enquire("cust-1001").spokenMessage()).doesNotContain("moved the amount");
    }

    @Test
    void offersAPersonForMoreTimeToPayRatherThanNegotiating() {
        // Stating overdue is a fact; agreeing a payment plan is a commitment.
        WorkflowResult result = enquire("cust-overdue-1");

        assertThat(result.spokenMessage()).contains("more time to pay").contains("put you through");
        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
    }

    @Test
    void statesDisconnectionRiskPlainlyAndHandsOver() {
        // The one billing call where being vague causes real harm.
        WorkflowResult result = enquire("cust-disconnect-1");

        assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
        assertThat(result.spokenMessage()).contains("supply is at risk");
    }

    @Test
    void handsOverWhenNoBillCanBeSeenRatherThanImplyingZero() {
        WorkflowResult result = enquire("cust-nobill-1");

        assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
        assertThat(result.spokenMessage()).contains("cannot see a current bill");
    }

    private WorkflowResult enquire(String customerReference) {
        return executor.run(workflow, new WorkflowContext(
                "metro-power", "call-1", customerReference, CustomerVerification.VERIFIED, false, Map.of()));
    }
}
