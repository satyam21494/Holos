package com.holos.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Real persistence (H2, via the actual repository and Spring context), a mocked Exotel client —
 * the same "seed/verify through the real write and read paths, mock only the external provider
 * boundary" shape {@code TwilioDemoCallApiTest} already established. */
@SpringBootTest(properties = {"agent.telephony-provisioning.enabled=true"})
@AutoConfigureMockMvc
class NumberProvisioningApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExotelPhoneNumberClient exotelPhoneNumberClient;

    @Autowired
    private AgentDefinitionRepository agentDefinitionRepository;

    @Autowired
    private TenantPhoneNumberRepository phoneNumberRepository;

    @Test
    void provisioningANumberPersistsItAndReturnsItInTheTenantsList() throws Exception {
        String tenant = "acme-bank-provisioning";
        when(exotelPhoneNumberClient.searchAvailable("1600"))
                .thenReturn(List.of(new ExotelAvailableNumber("+911600111222", "1600111222")));
        when(exotelPhoneNumberClient.purchase(any(), any()))
                .thenReturn(new ExotelPurchasedNumber("PN999", "+911600111222", "acme-bank OTP line"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/phone-numbers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"series":"TRANSACTIONAL_1600","friendlyName":"acme-bank OTP line"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phoneNumber", org.hamcrest.Matchers.is("+911600111222")))
                .andExpect(jsonPath("$.series", org.hamcrest.Matchers.is("TRANSACTIONAL_1600")))
                .andExpect(jsonPath("$.provider", org.hamcrest.Matchers.is("exotel")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/phone-numbers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].phoneNumber", org.hamcrest.Matchers.is("+911600111222")));
    }

    @Test
    void noAvailableNumberReturnsConflictNotAServerError() throws Exception {
        String tenant = "acme-bank-no-numbers";
        when(exotelPhoneNumberClient.searchAvailable("140")).thenReturn(List.of());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/phone-numbers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"series":"PROMOTIONAL_140"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void aTenantWithNoProvisionedNumbersSeesAnEmptyList() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/acme-bank-empty-numbers/phone-numbers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(0)));
    }

    @Test
    void bindingAnAgentToAProvisionedNumberShowsUpInTheTenantsList() throws Exception {
        String tenant = "acme-bank-agent-binding";
        AgentDefinition agent = agentDefinitionRepository.save(
                new AgentDefinition(tenant, "Utilities Agent", "utilities"));
        when(exotelPhoneNumberClient.searchAvailable("1600"))
                .thenReturn(List.of(new ExotelAvailableNumber("+911600333444", "1600333444")));
        when(exotelPhoneNumberClient.purchase(any(), any()))
                .thenReturn(new ExotelPurchasedNumber("PN998", "+911600333444", "acme-bank OTP line"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/phone-numbers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"series":"TRANSACTIONAL_1600","friendlyName":"acme-bank OTP line"}
                                """))
                .andExpect(status().isCreated());
        long numberId = phoneNumberRepository.findByTenantIdOrderByProvisionedAtDesc(tenant).get(0).getId();

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/phone-numbers/" + numberId + "/agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentId\":\"" + agent.getAgentId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agentId", org.hamcrest.Matchers.is(agent.getAgentId())));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/phone-numbers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].agentId", org.hamcrest.Matchers.is(agent.getAgentId())));
    }

    @Test
    void bindingToAnAgentFromAnotherTenantIsRejected() throws Exception {
        String tenant = "acme-bank-cross-tenant";
        AgentDefinition otherTenantsAgent = agentDefinitionRepository.save(
                new AgentDefinition("some-other-tenant", "Their Agent", "utilities"));
        when(exotelPhoneNumberClient.searchAvailable("1600"))
                .thenReturn(List.of(new ExotelAvailableNumber("+911600555666", "1600555666")));
        when(exotelPhoneNumberClient.purchase(any(), any()))
                .thenReturn(new ExotelPurchasedNumber("PN997", "+911600555666", "acme-bank OTP line"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/phone-numbers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"series":"TRANSACTIONAL_1600","friendlyName":"acme-bank OTP line"}
                                """))
                .andExpect(status().isCreated());
        long numberId = phoneNumberRepository.findByTenantIdOrderByProvisionedAtDesc(tenant).get(0).getId();

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/phone-numbers/" + numberId + "/agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentId\":\"" + otherTenantsAgent.getAgentId() + "\"}"))
                .andExpect(status().isNotFound());
    }
}
