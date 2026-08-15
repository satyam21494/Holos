package com.bankvoiceagent.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.utilities.MockUtilityAccountClient;
import com.bankvoiceagent.industry.utilities.UtilityAccountClient;
import com.bankvoiceagent.industry.utilities.workflow.BillEnquiryWorkflow;
import com.bankvoiceagent.industry.utilities.workflow.MeterReadingSubmissionWorkflow;
import com.bankvoiceagent.industry.utilities.workflow.OutageReportWorkflow;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import com.bankvoiceagent.tenant.TenantRecord;
import com.bankvoiceagent.tenant.policy.TenantPolicyProperties;
import com.bankvoiceagent.tenant.policy.TenantPolicyProvider;
import com.bankvoiceagent.tenant.policy.TenantPolicyValidator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Registration makes a workflow available to the platform; tenant policy decides whether this caller
 * can reach it. Without this gate, shipping a workflow would silently switch it on for every discom
 * already in production — including ones that do not operate that process at all.
 */
class LifecycleRoutingPolicyTest {

    private static final String TENANT = "torrent-power";

    private TenantPolicyProperties properties;
    private LifecycleWorkflowRegistry registry;
    private LifecycleConversationRouter router;

    @BeforeEach
    void setUp() {
        UtilityAccountClient client = new MockUtilityAccountClient();
        properties = new TenantPolicyProperties();
        TenantPolicyProvider policies = new TenantPolicyProvider(properties);

        registry = new LifecycleWorkflowRegistry(List.of(
                new MeterReadingSubmissionWorkflow(client, policies),
                new BillEnquiryWorkflow(client, policies),
                new OutageReportWorkflow(client)));
        registry.index();

        TenantRecord tenant = mock(TenantRecord.class);
        when(tenant.getIndustry()).thenReturn(IndustryType.UTILITIES);
        TenantOnboardingService onboarding = mock(TenantOnboardingService.class);
        when(onboarding.requireActive(TENANT)).thenReturn(tenant);

        router = new LifecycleConversationRouter(
                registry, new WorkflowExecutor(event -> { }), onboarding, policies);
    }

    @Test
    void aTenantThatRestrictsNothingReachesEveryRegisteredWorkflow() {
        assertThat(router.resolve(session(), CallIntent.METER_READING)).isPresent();
        assertThat(router.resolve(session(), CallIntent.BILL_ENQUIRY)).isPresent();
        assertThat(router.resolve(session(), CallIntent.OUTAGE_REPORT)).isPresent();
    }

    @Test
    void aWorkflowTheTenantHasNotEnabledIsUnreachable() {
        // The discom takes bill enquiries by voice but handles outages through its own control room.
        entry().setEnabledWorkflows(Set.of("billing_inquiry"));

        assertThat(router.resolve(session(), CallIntent.BILL_ENQUIRY)).isPresent();
        assertThat(router.resolve(session(), CallIntent.OUTAGE_REPORT)).isEmpty();
        assertThat(router.resolve(session(), CallIntent.METER_READING)).isEmpty();
    }

    @Test
    void aRunAlreadyUnderWayStillResumesAfterTheWorkflowIsDisabled() {
        // An operator narrowing the list must not strand a caller who has already given a slot and
        // is waiting to be told what happened to it.
        CallSession session = session();
        session.beginWorkflowRun("meter_reading_submission");
        entry().setEnabledWorkflows(Set.of("billing_inquiry"));

        assertThat(router.resume(session)).isPresent();
    }

    @Test
    void aMisspelledWorkflowKeyFailsStartupInsteadOfSilentlyDisablingIt() {
        // The inverted failure this guards: an unmatched key reads as "not enabled", so a typo takes
        // the workflow off the phone with nothing in the logs to say why. The message has to name the
        // real keys, because the whole problem is that the operator believed they had.
        entry().setEnabledWorkflows(Set.of("outage_status"));

        assertThatThrownBy(() -> new TenantPolicyValidator(properties, registry).validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("torrent-power -> outage_status")
                .hasMessageContaining("outage_report");
    }

    @Test
    void correctlySpelledKeysStartCleanly() {
        entry().setEnabledWorkflows(Set.of("billing_inquiry", "meter_reading_submission"));

        new TenantPolicyValidator(properties, registry).validate();
    }

    private TenantPolicyProperties.Entry entry() {
        return properties.getTenants()
                .computeIfAbsent(TENANT, ignored -> new TenantPolicyProperties.Entry());
    }

    private CallSession session() {
        return new CallSession("call-1", "+919000000000", TENANT);
    }
}
