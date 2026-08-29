package com.holos.onboarding;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.AgentVersionStatus;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowNode;
import com.holos.agent.FlowTestSessionService;
import com.holos.industry.IndustryType;
import com.holos.provider.telephony.DltPlatform;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import com.holos.provider.telephony.TenantDltRegistrationService;
import com.holos.provider.telephony.TenantTelephonyCredentialService;
import com.holos.telephony.NumberProvisioningService;
import com.holos.telephony.PhoneNumberSeries;
import com.holos.telephony.TenantPhoneNumber;
import com.holos.telephony.TenantPhoneNumberRepository;
import com.holos.tenant.TenantOnboardingRequest;
import com.holos.tenant.TenantOnboardingService;
import com.holos.workflow.WorkflowPhase;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drives every step through the real service each derives from — never asserting on a step in
 * isolation from the state that is supposed to flip it — since {@link OnboardingService}'s whole
 * point is that its answer can never disagree with what actually happened.
 */
@SpringBootTest
@Transactional
class OnboardingServiceTest {

    /** {@code carrier_connected} exercises a real {@code TenantTelephonyCredentialService.connect},
     * which refuses to run at all without this — see {@code TenantTelephonyCredentialApiTest} for
     * the same setup. */
    @BeforeAll
    static void configureCredentialEncryptionKey() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Autowired
    private OnboardingService onboardingService;

    @Autowired
    private TenantOnboardingService tenantOnboardingService;

    @Autowired
    private AgentVersionService agentVersionService;

    @Autowired
    private FlowTestSessionService flowTestSessionService;

    @Autowired
    private TenantTelephonyCredentialService telephonyCredentialService;

    @Autowired
    private TenantDltRegistrationService dltRegistrationService;

    @Autowired
    private NumberProvisioningService numberProvisioningService;

    @Autowired
    private TenantPhoneNumberRepository phoneNumberRepository;

    @Test
    void aFreshTenantHasOnlyWorkspaceCreatedComplete() {
        String tenant = "onboarding-fresh";
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                tenant, "Fresh Co", IndustryType.UTILITIES, null, null, "owner@fresh.example", null, null));

        OnboardingStatusResponse status = onboardingService.status(tenant);

        assertThat(stepComplete(status, "workspace_created")).isTrue();
        assertThat(stepComplete(status, "agent_drafted")).isFalse();
        assertThat(stepComplete(status, "agent_tested")).isFalse();
        assertThat(stepComplete(status, "carrier_connected")).isFalse();
        assertThat(stepComplete(status, "dlt_registered")).isFalse();
        assertThat(stepComplete(status, "live")).isFalse();
        // Default market profile is INDIA when unconfigured (TenantMarketProfileProvider) -- so DLT
        // is applicable here, not silently skipped.
        assertThat(stepApplicable(status, "dlt_registered")).isTrue();
    }

    @Test
    void everyStepFlipsAsTheRealUnderlyingActionHappens() {
        String tenant = "onboarding-full-walk";
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                tenant, "Full Walk Co", IndustryType.UTILITIES, null, null, "owner@fullwalk.example", null, null));

        AgentDefinition agent = agentVersionService.createAgent(tenant, "Meter Agent", "utilities");
        assertThat(stepComplete(onboardingService.status(tenant), "agent_drafted")).isTrue();
        assertThat(stepComplete(onboardingService.status(tenant), "agent_tested")).isFalse();

        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")), List.of());
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, graph);
        flowTestSessionService.start(tenant, agent.getAgentId(), version.getVersionId());
        assertThat(stepComplete(onboardingService.status(tenant), "agent_tested")).isTrue();

        assertThat(stepComplete(onboardingService.status(tenant), "carrier_connected")).isFalse();
        telephonyCredentialService.connect(
                tenant, TelephonyCredentialProvider.TWILIO, "AC123", "token", null, "+15551234567", null,
                null, null, null, null, "test");
        assertThat(stepComplete(onboardingService.status(tenant), "carrier_connected")).isTrue();

        assertThat(stepComplete(onboardingService.status(tenant), "dlt_registered")).isFalse();
        dltRegistrationService.start(tenant, DltPlatform.JIO_TRUECONNECT, "Full Walk Co", "GST123", "PAN123", "Owner");
        dltRegistrationService.confirmEntityApproved(tenant, "entity-1");
        dltRegistrationService.submitSenderId(tenant, "FULLWK");
        dltRegistrationService.confirmSenderIdApproved(tenant, "FULLWK");
        dltRegistrationService.submitTemplate(tenant, "Your OTP is {#var#}");
        dltRegistrationService.confirmTemplateApproved(tenant, "tmpl-1");
        assertThat(stepComplete(onboardingService.status(tenant), "dlt_registered")).isFalse();
        dltRegistrationService.activate(tenant, null, null, null, null);
        assertThat(stepComplete(onboardingService.status(tenant), "dlt_registered")).isTrue();

        assertThat(stepComplete(onboardingService.status(tenant), "live")).isFalse();
        // NumberProvisioningService.provision makes a real Exotel API call -- saving the record
        // directly is what NumberProvisioningServiceBindAgentTest already does to test bindAgent in
        // isolation from that; the "live" step only cares that a bound record exists.
        TenantPhoneNumber number = phoneNumberRepository.save(new TenantPhoneNumber(
                tenant, "+911600" + Math.abs(tenant.hashCode()), PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "PN1", "Main line"));
        numberProvisioningService.bindAgent(tenant, number.getId(), agent.getAgentId());
        // Bound but not yet promoted -- "live" needs both a production version and a bound number.
        assertThat(stepComplete(onboardingService.status(tenant), "live")).isFalse();
        agentVersionService.promote(version, AgentVersionStatus.STAGING, "ops@holos");
        agentVersionService.promote(version, AgentVersionStatus.PRODUCTION, "ops@holos");
        assertThat(stepComplete(onboardingService.status(tenant), "live")).isTrue();

        OnboardingStatusResponse finalStatus = onboardingService.status(tenant);
        assertThat(finalStatus.completedCount()).isEqualTo(finalStatus.applicableCount());
    }

    @Test
    void testingASinglePromptVersionDoesNotMarkTheAgentTested() {
        // FlowTestSessionService refuses SINGLE_PROMPT outright -- markTested only ever runs on a
        // successful start, so a rejected attempt must not silently satisfy the checklist step.
        String tenant = "onboarding-single-prompt-refused";
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                tenant, "Co", IndustryType.UTILITIES, null, null, "owner@spr.example", null, null));
        AgentDefinition agent = agentVersionService.createAgent(tenant, "Prompt Agent", "utilities");
        agentVersionService.createSinglePromptVersion(agent, "You are a helpful assistant.");

        assertThat(stepComplete(onboardingService.status(tenant), "agent_tested")).isFalse();
    }

    private boolean stepComplete(OnboardingStatusResponse status, String key) {
        return status.steps().stream().filter(s -> s.key().equals(key)).findFirst().orElseThrow().complete();
    }

    private boolean stepApplicable(OnboardingStatusResponse status, String key) {
        return status.steps().stream().filter(s -> s.key().equals(key)).findFirst().orElseThrow().applicable();
    }
}
