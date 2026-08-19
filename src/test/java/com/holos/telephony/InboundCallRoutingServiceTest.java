package com.holos.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InboundCallRoutingServiceTest {

    private final TenantPhoneNumberRepository phoneNumberRepository = mock(TenantPhoneNumberRepository.class);
    private final AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
    private final InboundCallRoutingService routingService =
            new InboundCallRoutingService(phoneNumberRepository, agentDefinitionRepository);

    @Test
    void aNeverProvisionedNumberResolvesToNothing() {
        when(phoneNumberRepository.findByPhoneNumber("+911600999999")).thenReturn(Optional.empty());

        assertThat(routingService.resolve("+911600999999")).isEmpty();
    }

    @Test
    void aBlankOrNullDialedNumberResolvesToNothingWithoutQueryingTheRepository() {
        assertThat(routingService.resolve(null)).isEmpty();
        assertThat(routingService.resolve("")).isEmpty();
    }

    @Test
    void aBoundNumberResolvesTenantAndAgent() {
        TenantPhoneNumber number = new TenantPhoneNumber("acme-tenant", "+911600111222",
                PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "PN1", "OTP line");
        number.bindAgent(42L);
        AgentDefinition definition = mock(AgentDefinition.class);
        when(definition.getAgentId()).thenReturn("agt_utilities");
        when(phoneNumberRepository.findByPhoneNumber("+911600111222")).thenReturn(Optional.of(number));
        when(agentDefinitionRepository.findById(42L)).thenReturn(Optional.of(definition));

        InboundCallRoutingService.InboundRoute route = routingService.resolve("+911600111222").orElseThrow();

        assertThat(route.tenantId()).isEqualTo("acme-tenant");
        assertThat(route.agentId()).isEqualTo("agt_utilities");
    }

    @Test
    void aTenantOwnedButUnboundNumberResolvesTenantWithNoAgent() {
        TenantPhoneNumber number = new TenantPhoneNumber("acme-tenant", "+911600111222",
                PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "PN1", "OTP line");
        when(phoneNumberRepository.findByPhoneNumber("+911600111222")).thenReturn(Optional.of(number));

        InboundCallRoutingService.InboundRoute route = routingService.resolve("+911600111222").orElseThrow();

        assertThat(route.tenantId()).isEqualTo("acme-tenant");
        assertThat(route.agentId()).isNull();
    }
}
