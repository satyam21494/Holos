package com.bankvoiceagent.tenant.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.industry.utilities.MockUtilityAccountClient;
import com.bankvoiceagent.industry.utilities.UtilityAccountClient;
import com.bankvoiceagent.industry.utilities.workflow.MeterReadingSubmissionWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowExecutor;
import com.bankvoiceagent.workflow.WorkflowResult;
import com.bankvoiceagent.workflow.WorkflowStatus;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The point of the policy layer, stated as tests: onboarding a second distribution company must be a
 * configuration change, not a code change.
 *
 * <p>Each test here runs the <em>same</em> workflow instance for two tenants and asserts they behave
 * differently. If any of these could pass with the thresholds back as constants, the layer would not
 * be earning its place.
 */
class TenantUtilityPolicyTest {

    /** Domestic network — the defaults suit it. */
    private static final String DOMESTIC = "metro-power";

    /** Industrial-heavy network whose plausible consumption is an order of magnitude larger. */
    private static final String INDUSTRIAL = "torrent-power";

    private UtilityAccountClient client;
    private WorkflowExecutor executor;
    private TenantPolicyProperties properties;
    private TenantPolicyProvider policies;

    @BeforeEach
    void setUp() {
        client = new MockUtilityAccountClient();
        executor = new WorkflowExecutor(event -> { });
        properties = new TenantPolicyProperties();
        policies = new TenantPolicyProvider(properties);
    }

    @Test
    void anUnconfiguredTenantGetsTheDefaultsRatherThanZeroes() {
        // The failure this guards: an unset threshold read as 0, which would reject every reading.
        UtilityPolicy policy = policies.utilityPolicyFor("never-heard-of-it");

        assertThat(policy.implausibleIncrease()).isEqualTo(50_000L);
        assertThat(policy.acceptsSelfReadings()).isTrue();
        assertThat(policy.allows("meter_reading_submission")).isTrue();
    }

    @Test
    void configuringOneFieldDoesNotResetTheOthers() {
        // Field-level fallback: a restated value is a value that drifts.
        entryFor(INDUSTRIAL).setImplausibleIncrease(500_000L);

        UtilityPolicy policy = policies.utilityPolicyFor(INDUSTRIAL);

        assertThat(policy.implausibleIncrease()).isEqualTo(500_000L);
        assertThat(policy.notableIncreaseRatio()).isEqualTo(1.3d);
        assertThat(policy.meterDigitsMax()).isEqualTo(8);
    }

    @Test
    void theSameJumpIsImplausibleForOneUtilityAndRoutineForAnother() {
        // The whole slice in one test. A 100,000-unit month is a misheard digit on a domestic
        // network and a normal month on an industrial one, and the same code must serve both.
        entryFor(INDUSTRIAL).setImplausibleIncrease(500_000L);
        MeterReadingSubmissionWorkflow workflow = new MeterReadingSubmissionWorkflow(client, policies);

        WorkflowResult domestic = executor.run(workflow, confirmedReading(DOMESTIC, "148000"));
        WorkflowResult industrial = executor.run(workflow, confirmedReading(INDUSTRIAL, "148000"));

        assertThat(domestic.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(domestic.spokenMessage()).contains("much higher than I would expect");
        assertThat(industrial.status()).isEqualTo(WorkflowStatus.COMPLETED);
    }

    @Test
    void aUtilityThatDoesNotTakeSelfReadingsSaysSoInsteadOfSwallowingOne() {
        // Piped-gas networks commonly read meters themselves. Accepting a reading and discarding it
        // would leave the customer believing their bill will be corrected.
        entryFor("gujarat-gas").setAcceptsSelfReadings(false);

        WorkflowResult result = executor.run(
                new MeterReadingSubmissionWorkflow(client, policies),
                confirmedReading("gujarat-gas", "48900"));

        assertThat(result.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.spokenMessage()).contains("taken by a meter reader");
        // The refusal has to be real, not just spoken: the baseline is untouched by the attempt.
        assertThat(client.lastReading("gujarat-gas", "meter-1001").orElseThrow().value())
                .isEqualTo(48250L);
    }

    @Test
    void theSpokenReadingLengthFollowsTheTenantsMeters() {
        // A five-digit utterance is a reading on a domestic network and too short to be one on a
        // network whose meters are eight digits.
        entryFor(INDUSTRIAL).setMeterDigitsMin(8);
        entryFor(INDUSTRIAL).setMeterDigitsMax(10);
        MeterReadingSubmissionWorkflow workflow = new MeterReadingSubmissionWorkflow(client, policies);

        assertThat(workflow.extractSlotValue("meter_reading", "my reading is 48900", DOMESTIC))
                .contains("48900");
        assertThat(workflow.extractSlotValue("meter_reading", "my reading is 48900", INDUSTRIAL))
                .isEmpty();
        assertThat(workflow.extractSlotValue("meter_reading", "my reading is 481900235", INDUSTRIAL))
                .contains("481900235");
    }

    @Test
    void aTenantCannotConfigureMeterLengthIntoPaymentCardTerritory() {
        // The bound is a safety property, not a preference: 13-19 digits is a card. A deployment
        // that tries this must fail at startup, not the first time a customer reads a card aloud.
        assertThatThrownBy(() -> new UtilityPolicy(Set.of(), 50_000L, 3, 16, 1.3d, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("payment card");
    }

    @Test
    void aCardNumberIsStillNotCapturedAtTheLongestConfigurableMeter() {
        entryFor(INDUSTRIAL).setMeterDigitsMax(UtilityPolicy.MAX_METER_DIGITS);

        assertThat(new MeterReadingSubmissionWorkflow(client, policies)
                .extractSlotValue("meter_reading", "4539578763621486", INDUSTRIAL))
                .isEmpty();
    }

    @Test
    void anImplausibleIncreaseOfZeroIsRefusedRatherThanTakenLiterally() {
        // Zero would reject every reading. Leaving it unset is how you take the default.
        assertThatThrownBy(() -> new UtilityPolicy(Set.of(), 0L, 3, 8, 1.3d, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("leave it unset");
    }

    @Test
    void anEmptyEnabledListMeansEverythingRatherThanNothing() {
        // The dangerous reading of an unset list. A tenant onboarded without a workflow list must
        // keep working, not go silent.
        assertThat(policies.utilityPolicyFor(DOMESTIC).allows("outage_report")).isTrue();
    }

    @Test
    void anEnabledListRestrictsToExactlyWhatItNames() {
        entryFor(INDUSTRIAL).setEnabledWorkflows(Set.of("billing_inquiry"));

        UtilityPolicy policy = policies.utilityPolicyFor(INDUSTRIAL);

        assertThat(policy.allows("billing_inquiry")).isTrue();
        assertThat(policy.allows("meter_reading_submission")).isFalse();
    }

    private TenantPolicyProperties.Entry entryFor(String tenantId) {
        return properties.getTenants().computeIfAbsent(tenantId, ignored -> new TenantPolicyProperties.Entry());
    }

    private WorkflowContext confirmedReading(String tenantId, String reading) {
        return new WorkflowContext(
                tenantId, "call-1", "cust-1001", CustomerVerification.VERIFIED,
                true, Map.of("meter_reading", reading));
    }
}
