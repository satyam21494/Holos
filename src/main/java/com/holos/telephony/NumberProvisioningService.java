package com.holos.telephony;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Provisions a real phone number for a tenant in a given TRAI series and records the fact
 * durably. This is a real, cost-incurring provider action (Exotel rents the number per month once
 * purchased) — see {@code NumberProvisioningController} for why it stays behind an explicit,
 * disabled-by-default gate rather than being reachable without deliberate configuration.
 */
@Service
public class NumberProvisioningService {

    private final ExotelPhoneNumberClient client;
    private final TenantPhoneNumberRepository repository;
    private final AgentDefinitionRepository agentDefinitionRepository;

    public NumberProvisioningService(
            ExotelPhoneNumberClient client,
            TenantPhoneNumberRepository repository,
            AgentDefinitionRepository agentDefinitionRepository
    ) {
        this.client = client;
        this.repository = repository;
        this.agentDefinitionRepository = agentDefinitionRepository;
    }

    public TenantPhoneNumber provision(String tenantId, PhoneNumberSeries series, String friendlyName) {
        List<ExotelAvailableNumber> available = client.searchAvailable(series.getSearchPrefix());
        if (available.isEmpty()) {
            throw new NoAvailableNumberException(series);
        }

        ExotelAvailableNumber chosen = available.get(0);
        ExotelPurchasedNumber purchased = client.purchase(chosen.phoneNumber(), friendlyName);

        TenantPhoneNumber number = new TenantPhoneNumber(
                tenantId,
                purchased.phoneNumber(),
                series,
                "exotel",
                purchased.sid(),
                friendlyName
        );
        return repository.save(number);
    }

    public List<TenantPhoneNumber> listForTenant(String tenantId) {
        return repository.findByTenantIdOrderByProvisionedAtDesc(tenantId);
    }

    /** Binds a number to a tenant's own agent. Both lookups are tenant-scoped -- a number or agent
     * belonging to another tenant fails exactly like one that never existed, so this can never bind
     * a number to an agent it doesn't own. */
    public TenantPhoneNumber bindAgent(String tenantId, Long numberId, String agentId) {
        TenantPhoneNumber number = repository.findByIdAndTenantId(numberId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No phone number " + numberId + " for tenant: " + tenantId));
        AgentDefinition agentDefinition = agentDefinitionRepository.findByAgentIdAndTenantId(agentId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No agent " + agentId + " for tenant: " + tenantId));
        number.bindAgent(agentDefinition.getId());
        return repository.save(number);
    }

    public String resolveAgentId(TenantPhoneNumber number) {
        if (number.getAgentDefinitionId() == null) {
            return null;
        }
        return agentDefinitionRepository.findById(number.getAgentDefinitionId())
                .map(AgentDefinition::getAgentId)
                .orElse(null);
    }
}
