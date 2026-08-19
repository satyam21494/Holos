package com.holos.telephony;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Resolves which tenant -- and, if bound, which agent -- owns a dialed number, so an inbound call
 * can be routed to the right prompt instead of every call landing on the same demo agent regardless
 * of which tenant's number was called. An unresolved number (never provisioned through this
 * platform, e.g. the local demo line) is a legitimate, expected case, not an error -- callers fall
 * back to the platform default in that case, matching every other "no tenant configured" fallback in
 * this codebase.
 */
@Service
public class InboundCallRoutingService {

    private final TenantPhoneNumberRepository phoneNumberRepository;
    private final AgentDefinitionRepository agentDefinitionRepository;

    public InboundCallRoutingService(
            TenantPhoneNumberRepository phoneNumberRepository, AgentDefinitionRepository agentDefinitionRepository
    ) {
        this.phoneNumberRepository = phoneNumberRepository;
        this.agentDefinitionRepository = agentDefinitionRepository;
    }

    public Optional<InboundRoute> resolve(String dialedNumber) {
        if (dialedNumber == null || dialedNumber.isBlank()) {
            return Optional.empty();
        }
        return phoneNumberRepository.findByPhoneNumber(dialedNumber).map(number -> new InboundRoute(
                number.getTenantId(),
                Optional.ofNullable(number.getAgentDefinitionId())
                        .flatMap(agentDefinitionRepository::findById)
                        .map(AgentDefinition::getAgentId)
                        .orElse(null)
        ));
    }

    /** {@code agentId} is null when the number is bound to a tenant but not to any specific agent --
     * the call still resolves to the right tenant, just with the platform default prompt. */
    public record InboundRoute(String tenantId, String agentId) {
    }
}
