package com.holos.onboarding;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentVersionRepository;
import com.holos.agent.AgentVersionStatus;
import com.holos.provider.telephony.DltRegistrationStatus;
import com.holos.provider.telephony.TenantDltRegistrationRepository;
import com.holos.provider.telephony.TenantTelephonyCredentialRepository;
import com.holos.telephony.TenantPhoneNumberRepository;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Answers "what has this tenant actually done," derived fresh from real state on every request —
 * deliberately not a separate tracked-progress table. A checklist that records its own completion
 * can drift from reality (a credential gets revoked, an agent gets deleted) the moment the thing it
 * was tracking changes without it; one computed from the same repositories every other controller
 * already reads from cannot disagree with the product, by construction. The only new persisted bit
 * anywhere in this feature is {@code AgentDefinition.hasBeenTested} — see its own javadoc for why
 * that one genuinely cannot be derived from anything else.
 */
@Service
public class OnboardingService {

    private final AgentDefinitionRepository agentDefinitionRepository;
    private final AgentVersionRepository agentVersionRepository;
    private final TenantTelephonyCredentialRepository telephonyCredentialRepository;
    private final TenantDltRegistrationRepository dltRegistrationRepository;
    private final TenantPhoneNumberRepository phoneNumberRepository;
    private final TenantMarketProfileProvider marketProfileProvider;

    public OnboardingService(
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository,
            TenantTelephonyCredentialRepository telephonyCredentialRepository,
            TenantDltRegistrationRepository dltRegistrationRepository,
            TenantPhoneNumberRepository phoneNumberRepository,
            TenantMarketProfileProvider marketProfileProvider
    ) {
        this.agentDefinitionRepository = agentDefinitionRepository;
        this.agentVersionRepository = agentVersionRepository;
        this.telephonyCredentialRepository = telephonyCredentialRepository;
        this.dltRegistrationRepository = dltRegistrationRepository;
        this.phoneNumberRepository = phoneNumberRepository;
        this.marketProfileProvider = marketProfileProvider;
    }

    public OnboardingStatusResponse status(String tenantId) {
        List<AgentDefinition> agents = agentDefinitionRepository.findByTenantId(tenantId);
        boolean anyAgentDrafted = !agents.isEmpty();
        boolean anyAgentTested = agents.stream().anyMatch(AgentDefinition::isHasBeenTested);
        boolean carrierConnected = !telephonyCredentialRepository.findByTenantIdOrderByCreatedAtAsc(tenantId).isEmpty();
        boolean isIndia = marketProfileProvider.marketProfileFor(tenantId) == MarketProfile.INDIA;
        DltRegistrationStatus dltStatus = dltRegistrationRepository.findByTenantId(tenantId)
                .map(registration -> registration.getStatus())
                .orElse(DltRegistrationStatus.NOT_STARTED);
        boolean dltActive = dltStatus == DltRegistrationStatus.ACTIVE;
        boolean anyNumberBoundToAnAgent = phoneNumberRepository.findByTenantIdOrderByProvisionedAtDesc(tenantId)
                .stream()
                .anyMatch(number -> number.getAgentDefinitionId() != null);
        boolean anyProductionVersion =
                agentVersionRepository.existsByAgentDefinition_TenantIdAndStatus(tenantId, AgentVersionStatus.PRODUCTION);

        List<OnboardingStepResponse> steps = List.of(
                new OnboardingStepResponse(
                        "workspace_created", "Create your workspace", true, true,
                        "Done at signup."),
                new OnboardingStepResponse(
                        "agent_drafted", "Draft your first agent", anyAgentDrafted, true,
                        anyAgentDrafted ? "You have at least one agent." : "Start from the agent builder, or ask Conductor to draft one."),
                new OnboardingStepResponse(
                        "agent_tested", "Test it", anyAgentTested, true,
                        anyAgentTested ? "You've run a test conversation." : "Open an agent in the builder and click Test agent."),
                new OnboardingStepResponse(
                        "carrier_connected", "Connect a carrier", carrierConnected, true,
                        carrierConnected ? "A carrier is connected." : "Add a Twilio or Exotel account in Setup."),
                new OnboardingStepResponse(
                        "dlt_registered", "Register for DLT", dltActive, isIndia,
                        !isIndia ? "Not required outside India." : dltActive
                                ? "Your DLT registration is active." : "Required before any live SMS in India — status: " + dltStatus.name() + "."),
                new OnboardingStepResponse(
                        "live", "Put the agent on a number and go live", anyNumberBoundToAnAgent && anyProductionVersion, true,
                        anyNumberBoundToAnAgent && anyProductionVersion
                                ? "An agent is live on a number." : "Promote a version to production, then bind it to a number.")
        );

        return OnboardingStatusResponse.from(steps);
    }
}
