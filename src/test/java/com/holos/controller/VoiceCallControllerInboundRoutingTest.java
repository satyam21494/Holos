package com.holos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.telephony.PhoneNumberSeries;
import com.holos.telephony.TenantPhoneNumber;
import com.holos.telephony.TenantPhoneNumberRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Guards the bug found live-verifying #42: the TwiML response is the ONLY thing that carries a
 * resolved tenant/agent to the media WebSocket's own {@code startSession} call once Twilio/Exotel
 * actually connects (see {@code BankMediaStreamHandlerTest}'s "start" event tests for the other
 * half). If these {@code <Parameter>} values are missing here, that resolution never survives past
 * the initial webhook, no matter how correct {@code InboundCallRoutingService} itself is. */
@SpringBootTest
@AutoConfigureMockMvc
class VoiceCallControllerInboundRoutingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AgentDefinitionRepository agentDefinitionRepository;

    @Autowired
    private TenantPhoneNumberRepository phoneNumberRepository;

    @Test
    void aBoundNumberEmbedsTenantAndAgentAsStreamParameters() throws Exception {
        AgentDefinition agent = agentDefinitionRepository.save(
                new AgentDefinition("acme-inbound-routing-test", "Utilities Agent", "utilities"));
        TenantPhoneNumber number = new TenantPhoneNumber("acme-inbound-routing-test", "+911600777888",
                PhoneNumberSeries.TRANSACTIONAL_1600, "exotel", "manual-test-insert", "Test line");
        number.bindAgent(agent.getId());
        phoneNumberRepository.save(number);

        mockMvc.perform(post("/voice/twilio/inbound")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "call-routing-test-1")
                        .param("From", "+15559998888")
                        .param("To", "+911600777888"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString(
                        "<Parameter name=\"tenantId\" value=\"acme-inbound-routing-test\"/>")))
                .andExpect(content().string(Matchers.containsString(
                        "<Parameter name=\"agentId\" value=\"" + agent.getAgentId() + "\"/>")));
    }

    @Test
    void anUnboundNumberEmbedsOnlyThePlatformDefaultTenantAndNoAgentParameter() throws Exception {
        mockMvc.perform(post("/voice/twilio/inbound")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "call-routing-test-2")
                        .param("From", "+15559998888")
                        .param("To", "+911600000000"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString(
                        "<Parameter name=\"tenantId\" value=\"platform-demo\"/>")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("name=\"agentId\""))));
    }
}
