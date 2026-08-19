package com.holos.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NumberProvisioningServiceBindAgentTest {

    private final TenantPhoneNumberRepository phoneNumberRepository = mock(TenantPhoneNumberRepository.class);
    private final AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
    private final NumberProvisioningService service =
            new NumberProvisioningService(mock(ExotelPhoneNumberClient.class), phoneNumberRepository, agentDefinitionRepository);

    @Test
    void bindingAnAgentTheTenantOwnsSetsItOnTheNumber() {
        TenantPhoneNumber number = new TenantPhoneNumber("acme-tenant", "+911600111222",
                PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "PN1", "OTP line");
        AgentDefinition definition = mock(AgentDefinition.class);
        when(definition.getId()).thenReturn(42L);
        when(phoneNumberRepository.findByIdAndTenantId(1L, "acme-tenant")).thenReturn(Optional.of(number));
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(Optional.of(definition));
        when(phoneNumberRepository.save(any(TenantPhoneNumber.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TenantPhoneNumber bound = service.bindAgent("acme-tenant", 1L, "agt_utilities");

        assertThat(bound.getAgentDefinitionId()).isEqualTo(42L);
    }

    @Test
    void bindingRejectsANumberBelongingToAnotherTenant() {
        when(phoneNumberRepository.findByIdAndTenantId(1L, "other-tenant")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.bindAgent("other-tenant", 1L, "agt_whatever"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void bindingRejectsAnAgentBelongingToAnotherTenant() {
        TenantPhoneNumber number = new TenantPhoneNumber("acme-tenant", "+911600111222",
                PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "PN1", "OTP line");
        when(phoneNumberRepository.findByIdAndTenantId(1L, "acme-tenant")).thenReturn(Optional.of(number));
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_other-tenants-agent", "acme-tenant"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.bindAgent("acme-tenant", 1L, "agt_other-tenants-agent"))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
