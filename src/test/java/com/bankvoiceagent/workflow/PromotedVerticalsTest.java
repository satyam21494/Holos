package com.bankvoiceagent.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.industry.healthcare.MockPharmacyClient;
import com.bankvoiceagent.industry.healthcare.workflow.PrescriptionRefillWorkflow;
import com.bankvoiceagent.industry.insurance.MockClaimsClient;
import com.bankvoiceagent.industry.insurance.workflow.ClaimIntakeWorkflow;
import com.bankvoiceagent.industry.insurance.workflow.ClaimStatusWorkflow;
import com.bankvoiceagent.industry.retail.MockRetailOrderClient;
import com.bankvoiceagent.industry.retail.workflow.OrderStatusWorkflow;
import com.bankvoiceagent.industry.retail.workflow.ReturnRequestWorkflow;
import com.bankvoiceagent.industry.telecom.MockNetworkServiceClient;
import com.bankvoiceagent.industry.telecom.workflow.FaultReportWorkflow;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Behaviour of the verticals promoted onto the lifecycle. Each vertical's refusals are the point:
 * they encode a domain rule that would otherwise be a customer-facing mistake.
 */
class PromotedVerticalsTest {

    private WorkflowExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new WorkflowExecutor(event -> { });
    }

    @Nested
    class Healthcare {

        private final PrescriptionRefillWorkflow workflow =
                new PrescriptionRefillWorkflow(new MockPharmacyClient());

        @Test
        void refillsAnActivePrescription() {
            WorkflowResult result = run(workflow, verified(Map.of("medication_name", "amoxicillin")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(result.reference()).startsWith("rfl_");
        }

        @Test
        void neverRefillsAControlledSubstanceAutomatically() {
            WorkflowResult result = run(workflow, verified(Map.of("medication_name", "controlled-med")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("pharmacy team");
        }

        @Test
        void sendsAPrescriptionNeedingReviewToAPerson() {
            WorkflowResult result = run(workflow, verified(Map.of("medication_name", "review-med")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("prescriber");
        }

        @Test
        void treatsNoRefillsLeftAsARenewalRatherThanADeadEnd() {
            WorkflowResult result = run(workflow, verified(Map.of("medication_name", "expired-med")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("renewing");
        }

        @Test
        void refusesAPrescriptionThatIsNoLongerActive() {
            WorkflowResult result = run(workflow, verified(Map.of("medication_name", "stopped-med")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("not currently active");
        }

        @Test
        void requiresAVerifiedPatientBecausePrescriptionsAreHealthData() {
            WorkflowResult result = run(workflow,
                    context(CustomerVerification.PHONE_MATCHED, Map.of("medication_name", "amoxicillin")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
        }
    }

    @Nested
    class Insurance {

        private final MockClaimsClient claims = new MockClaimsClient();

        @Test
        void filesAFirstNoticeOfLoss() {
            WorkflowResult result = run(new ClaimIntakeWorkflow(claims),
                    verified(Map.of("loss_type", "collision", "loss_description", "someone hit my parked car")));

            assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(result.reference()).startsWith("clm_");
        }

        @Test
        void routesAnythingInvolvingInjuryStraightToAPerson() {
            WorkflowResult result = run(new ClaimIntakeWorkflow(claims),
                    verified(Map.of("loss_type", "collision", "loss_description", "my passenger was injured")));

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("hurt");
        }

        @Test
        void stillRecordsTheNoticeWhenCoverLooksLapsed() {
            // Refusing to record would leave the customer with no evidence of when they reported it.
            WorkflowContext lapsed = new WorkflowContext(
                    "safe-insure", "call-1", "cust-lapsed-1", CustomerVerification.VERIFIED, false,
                    Map.of("loss_type", "collision", "loss_description", "a scrape in a car park"));

            WorkflowResult result = run(new ClaimIntakeWorkflow(claims), lapsed);

            assertThat(result.reference()).startsWith("clm_");
            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("recorded your claim");
        }

        @Test
        void reportsAClaimStageUsingTheProvidersOwnLabel() {
            String reference = run(new ClaimIntakeWorkflow(claims),
                    verified(Map.of("loss_type", "theft", "loss_description", "bike taken"))).reference();

            WorkflowResult status = run(new ClaimStatusWorkflow(claims),
                    verified(Map.of("claim_reference", reference)));

            assertThat(status.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(status.spokenMessage()).contains("RECEIVED");
        }
    }

    @Nested
    class Retail {

        private final MockRetailOrderClient orders = new MockRetailOrderClient();

        @Test
        void distinguishesUnpaidFromLate() {
            // "On its way" would be false for an order that never started.
            WorkflowResult result = run(new OrderStatusWorkflow(orders),
                    identified(Map.of("order_reference", "unpaid-1001")));

            assertThat(result.spokenMessage()).contains("waiting on payment");
        }

        @Test
        void reportsTrackingForAShippedOrder() {
            WorkflowResult result = run(new OrderStatusWorkflow(orders),
                    identified(Map.of("order_reference", "delivered-1001")));

            assertThat(result.spokenMessage()).contains("shipped").contains("trk_");
        }

        @Test
        void refusesAReturnOnSomethingThatHasNotArrived() {
            WorkflowResult result = run(new ReturnRequestWorkflow(orders),
                    verified(Map.of("order_reference", "inflight-1001", "return_reason", "changed my mind"))
                            .confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
            assertThat(result.spokenMessage()).contains("has not arrived");
        }

        @Test
        void sendsAClosedReturnWindowToAPersonRatherThanRefusingOutright() {
            WorkflowResult result = run(new ReturnRequestWorkflow(orders),
                    verified(Map.of("order_reference", "old-delivered-1001", "return_reason", "faulty"))
                            .confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.HANDED_OFF);
            assertThat(result.spokenMessage()).contains("outside the return window");
        }

        @Test
        void opensAReturnOnADeliveredOrderInsideTheWindow() {
            WorkflowResult result = run(new ReturnRequestWorkflow(orders),
                    verified(Map.of("order_reference", "delivered-1001", "return_reason", "faulty")).confirmed());

            assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(result.reference()).startsWith("ret_");
        }
    }

    @Nested
    class Telecom {

        private final MockNetworkServiceClient network = new MockNetworkServiceClient();

        @Test
        void answersFromAKnownAreaOutageInsteadOfRaisingADuplicate() {
            WorkflowContext affected = new WorkflowContext(
                    "connect-mobile", "call-1", "sub-outage-1", CustomerVerification.PHONE_MATCHED, false,
                    Map.of("fault_symptom", "broadband is down"));

            WorkflowResult result = run(new FaultReportWorkflow(network), affected);

            assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(result.reference()).isEqualTo("TT-AREA-1001");
            assertThat(result.spokenMessage()).contains("area outage").contains("do not need to do anything");
        }

        @Test
        void raisesAFaultWhenThereIsNoKnownOutage() {
            WorkflowResult result = run(new FaultReportWorkflow(network),
                    identified(Map.of("fault_symptom", "line is crackling")));

            assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
            assertThat(result.reference()).startsWith("TT-");
            assertThat(result.spokenMessage()).contains("engineer");
        }
    }

    private WorkflowResult run(LifecycleWorkflow workflow, WorkflowContext context) {
        return executor.run(workflow, context);
    }

    private WorkflowContext verified(Map<String, String> slots) {
        return context(CustomerVerification.VERIFIED, slots);
    }

    private WorkflowContext identified(Map<String, String> slots) {
        return context(CustomerVerification.PHONE_MATCHED, slots);
    }

    private WorkflowContext context(CustomerVerification verification, Map<String, String> slots) {
        return new WorkflowContext("acme-tenant", "call-1", "cust-1001", verification, false, slots);
    }
}
