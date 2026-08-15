package com.bankvoiceagent.industry.utilities.workflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.industry.utilities.MockUtilityAccountClient;
import com.bankvoiceagent.industry.utilities.UtilityAccountClient;
import com.bankvoiceagent.tenant.policy.TenantPolicyProperties;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowExecutor;
import com.bankvoiceagent.workflow.WorkflowResult;
import com.bankvoiceagent.workflow.WorkflowStatus;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UtilitiesWorkflowTest {

    private static final String TENANT = "metro-water";

    private UtilityAccountClient client;
    private WorkflowExecutor executor;
    private TenantPolicyProvider policies;

    @BeforeEach
    void setUp() {
        client = new MockUtilityAccountClient();
        executor = new WorkflowExecutor(event -> { });
        policies = new TenantPolicyProvider(new TenantPolicyProperties());
    }

    // ---------- meter reading ----------

    @Test
    void acceptsAPlausibleMeterReading() {
        WorkflowResult result = submitReading("48900");

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(result.reference()).startsWith("rdg_");
        assertThat(result.spokenMessage()).contains("48900");
    }

    @Test
    void refusesAReadingThatGoesBackwards() {
        // Meters only count up; a lower reading means it was misheard, not that usage reversed.
        WorkflowResult result = submitReading("100");

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).contains("lower than your last one");
    }

    @Test
    void acceptsAReadingThatWrappedPastTheMeterRollover() {
        // A mechanical dial rolls 99,850 -> 00,120. Refusing that would send every legitimate
        // rollover to a human.
        client.submitReading(TENANT, "meter-1001", 99850L);

        WorkflowResult result = submitReading("120");

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
    }

    @Test
    void stillRefusesABackwardsReadingThatIsNotARollover() {
        client.submitReading(TENANT, "meter-1001", 48250L);

        WorkflowResult result = submitReading("100");

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).contains("lower than your last one");
    }

    @Test
    void acceptsAReadingSpokenAsDigits() {
        WorkflowResult result = executor.run(
                new MeterReadingSubmissionWorkflow(client, policies),
                context(CustomerVerification.VERIFIED, Map.of()).confirmed());

        // The workflow asks for the reading; the extractor is what turns speech into the value.
        assertThat(new MeterReadingSubmissionWorkflow(client, policies)
                .extractSlotValue("meter_reading", "four eight nine zero zero", TENANT))
                .contains("48900");
        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);
    }

    @Test
    void refusesAnImplausiblyLargeJump() {
        // The classic voice failure: an extra digit heard on the end.
        WorkflowResult result = submitReading("489000");

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).contains("much higher than I would expect");
    }

    @Test
    void asksAgainWhenNoDigitsWereHeard() {
        WorkflowResult result = submitReading("erm, I am not sure");

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).contains("did not catch a meter reading");
    }

    @Test
    void aReadingIsNotSubmittedBeforeTheCustomerConfirms() {
        WorkflowResult result = executor.run(
                new MeterReadingSubmissionWorkflow(client, policies),
                context(CustomerVerification.VERIFIED, Map.of("meter_reading", "48900")));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        assertThat(result.spokenMessage()).contains("48900");
    }

    @Test
    void aReadingIsNotSubmittedByAnUnverifiedCustomer() {
        WorkflowResult result = executor.run(
                new MeterReadingSubmissionWorkflow(client, policies),
                context(CustomerVerification.PHONE_MATCHED, Map.of("meter_reading", "48900")).confirmed());

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
    }

    @Test
    void anAcceptedReadingBecomesTheBaselineForTheNextOne() {
        submitReading("48900");

        // 48900 is now the last reading, so 48800 must be refused as going backwards.
        assertThat(submitReading("48800").status()).isEqualTo(WorkflowStatus.REJECTED);
    }

    // ---------- outage ----------

    @Test
    void reportsNoKnownOutageAndOffersToRaiseOne() {
        WorkflowResult result = executor.run(
                new OutageStatusWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of()));

        assertThat(result.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(result.spokenMessage()).contains("not seeing a reported outage");
    }

    @Test
    void outageStatusDoesNotRequireFullVerification() {
        // During an outage callers arrive in volume and often cannot complete step-up.
        WorkflowResult result = executor.run(
                new OutageStatusWorkflow(client),
                context(CustomerVerification.ANONYMOUS, Map.of()));

        assertThat(result.status()).isNotEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
    }

    @Test
    void reportingAnOutageReturnsAReferenceAndThenShowsAsKnown() {
        WorkflowResult reported = executor.run(
                new OutageReportWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of("outage_description", "power is off")));

        assertThat(reported.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(reported.reference()).startsWith("otg_");

        WorkflowResult status = executor.run(
                new OutageStatusWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of()));
        assertThat(status.spokenMessage()).contains("crew");
    }

    @Test
    void aSecondReportDoesNotRaiseADuplicateCase() {
        WorkflowResult first = executor.run(
                new OutageReportWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of("outage_description", "power is off")));

        WorkflowResult second = executor.run(
                new OutageReportWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of("outage_description", "still off")));

        assertThat(second.reference()).isEqualTo(first.reference());
        assertThat(second.spokenMessage()).contains("already reported");
    }

    @Test
    void anOutageReportStillWarnsAboutHazards() {
        WorkflowResult result = executor.run(
                new OutageReportWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of("outage_description", "power is off")));

        assertThat(result.spokenMessage()).contains("smell gas");
    }

    @Test
    void anOutageReportAsksWhatIsHappeningWhenNothingWasCollected() {
        WorkflowResult result = executor.run(
                new OutageReportWorkflow(client),
                context(CustomerVerification.PHONE_MATCHED, Map.of()));

        assertThat(result.status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);
        assertThat(result.spokenMessage()).contains("what you are seeing");
    }

    private WorkflowResult submitReading(String reading) {
        return executor.run(
                new MeterReadingSubmissionWorkflow(client, policies),
                context(CustomerVerification.VERIFIED, Map.of("meter_reading", reading)).confirmed());
    }

    private WorkflowContext context(CustomerVerification verification, Map<String, String> slots) {
        return new WorkflowContext(TENANT, "call-1", "cust-1001", verification, false, slots);
    }
}
