package com.bankvoiceagent.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bankvoiceagent.voice.TwilioOutboundCallClient;
import com.bankvoiceagent.voice.TwilioOutboundCallCommand;
import com.bankvoiceagent.voice.TwilioOutboundCallResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "agent.public-base-url=https://demo.ngrok-free.dev",
        "agent.voice.twilio.account-sid=AC12345678901234567890123456789012",
        "agent.voice.twilio.auth-token=test-token",
        "agent.voice.twilio.from-number=+15551234567",
        "agent.voice.twilio.demo-to-number=+919999999999"
})
@AutoConfigureMockMvc
class TwilioDemoCallApiTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TwilioOutboundCallClient outboundCallClient;

    @Test
    void startsOutboundTwilioDemoCall() throws Exception {
        when(outboundCallClient.createCall(any()))
                .thenReturn(new TwilioOutboundCallResult("CA123", "queued"));

        String body = mockMvc.perform(post("/api/v1/voice/twilio/demo-call")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "toNumber": "+918888888888"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"provider\":\"TWILIO\"")
                .contains("\"callSid\":\"CA123\"")
                .contains("\"status\":\"queued\"")
                .contains("\"toNumber\":\"+918888888888\"")
                .contains("\"webhookUrl\":\"https://demo.ngrok-free.dev/voice/twilio/inbound\"");

        ArgumentCaptor<TwilioOutboundCallCommand> captor = ArgumentCaptor.forClass(TwilioOutboundCallCommand.class);
        verify(outboundCallClient).createCall(captor.capture());
        assertThat(captor.getValue().fromNumber()).isEqualTo("+15551234567");
        assertThat(captor.getValue().toNumber()).isEqualTo("+918888888888");
        assertThat(captor.getValue().webhookUrl()).isEqualTo("https://demo.ngrok-free.dev/voice/twilio/inbound");
        assertThat(captor.getValue().statusCallbackUrl()).isEqualTo("https://demo.ngrok-free.dev/voice/twilio/status");
    }

    @Test
    void usesConfiguredDemoDestinationWhenRequestOmitsNumber() throws Exception {
        when(outboundCallClient.createCall(any()))
                .thenReturn(new TwilioOutboundCallResult("CA456", "queued"));

        mockMvc.perform(post("/api/v1/voice/twilio/demo-call")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        ArgumentCaptor<TwilioOutboundCallCommand> captor = ArgumentCaptor.forClass(TwilioOutboundCallCommand.class);
        verify(outboundCallClient).createCall(captor.capture());
        assertThat(captor.getValue().toNumber()).isEqualTo("+919999999999");
    }
}
