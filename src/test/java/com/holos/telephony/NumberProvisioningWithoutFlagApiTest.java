package com.holos.telephony;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** The default configuration -- no {@code agent.telephony-provisioning.enabled} override, so it's
 * false, the real default a live deployment starts with. Confirms the fix described on {@link
 * NumberProvisioningController}'s own javadoc: {@code GET} and {@code PUT} work regardless, only
 * {@code POST} (the real, cost-incurring action) is refused. */
@SpringBootTest
@AutoConfigureMockMvc
class NumberProvisioningWithoutFlagApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantPhoneNumberRepository phoneNumberRepository;

    @Autowired
    private AgentDefinitionRepository agentDefinitionRepository;

    @Test
    void listingIsAlwaysAvailableEvenWithoutTheFlag() throws Exception {
        String tenant = "acme-bank-no-flag-list";
        phoneNumberRepository.save(new TenantPhoneNumber(
                tenant, "+911600909091", PhoneNumberSeries.TRANSACTIONAL_1600, "seed", "PN-no-flag-list", "Seeded line"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/phone-numbers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].phoneNumber", Matchers.is("+911600909091")));
    }

    @Test
    void bindingAnAgentIsAlwaysAvailableEvenWithoutTheFlag() throws Exception {
        String tenant = "acme-bank-no-flag-bind";
        TenantPhoneNumber number = phoneNumberRepository.save(new TenantPhoneNumber(
                tenant, "+911600909092", PhoneNumberSeries.TRANSACTIONAL_1600, "seed", "PN-no-flag-bind", "Seeded line"));
        AgentDefinition agent = agentDefinitionRepository.save(
                new AgentDefinition(tenant, "No-flag Agent", "utilities"));

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/phone-numbers/" + number.getId() + "/agent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentId\":\"" + agent.getAgentId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agentId", Matchers.is(agent.getAgentId())));
    }

    @Test
    void provisioningIsRefusedWithoutTheFlag() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/acme-bank-no-flag-provision/phone-numbers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"series":"TRANSACTIONAL_1600","friendlyName":"Should be refused"}
                                """))
                .andExpect(status().isServiceUnavailable());
    }
}
