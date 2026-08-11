package com.bankvoiceagent.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class VoiceInterfaceApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesBrowserVoiceDemo() throws Exception {
        mockMvc.perform(get("/voice/demo"))
                .andExpect(status().is3xxRedirection());

        String page = mockMvc.perform(get("/voice-demo.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("Holos Voice Demo")
                .contains("/media-stream")
                .contains("/assets/voice-demo.js")
                .contains("Test banking intents");

        String script = mockMvc.perform(get("/assets/voice-demo.js"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(script)
                .contains("SpeechRecognition")
                .contains("deviceId: browserDeviceId()");
    }

    @Test
    void twilioInboundReturnsStreamingTwiml() throws Exception {
        String body = mockMvc.perform(post("/voice/twilio/inbound")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "twilio-call-1")
                        .param("From", "+15551234567"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("<Response>")
                .contains("<Connect>")
                .contains("<Stream url=\"ws://localhost:8080/media-stream\">")
                .contains("<Parameter name=\"sessionId\" value=\"twilio-call-1\"/>")
                .contains("<Parameter name=\"caller\" value=\"+15551234567\"/>")
                .contains("<Parameter name=\"provider\" value=\"TWILIO\"/>");
    }

    @Test
    void exotelInboundReturnsStreamingXml() throws Exception {
        String body = mockMvc.perform(post("/voice/exotel/inbound")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallUUID", "exotel-call-1")
                        .param("FromNumber", "+919999999999"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("<Response>")
                .contains("<Stream url=\"ws://localhost:8080/media-stream\">")
                .contains("<Parameter name=\"sessionId\" value=\"exotel-call-1\"/>")
                .contains("<Parameter name=\"provider\" value=\"EXOTEL\"/>");
    }

    @Test
    void acceptsTelephonyStatusCallbacks() throws Exception {
        String twilio = mockMvc.perform(post("/voice/twilio/status")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallSid", "twilio-call-1")
                        .param("CallStatus", "completed"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String exotel = mockMvc.perform(post("/voice/exotel/status")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("CallUUID", "exotel-call-1")
                        .param("Status", "completed"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(twilio).contains("\"provider\":\"TWILIO\"", "\"callStatus\":\"completed\"");
        assertThat(exotel).contains("\"provider\":\"EXOTEL\"", "\"callStatus\":\"completed\"");
    }

    @Test
    void acceptsOpenAiRealtimeIncomingWebhook() throws Exception {
        String body = mockMvc.perform(post("/openai/realtime/incoming")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "openai-call-1",
                                  "type": "realtime.call.incoming"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"provider\":\"OPENAI_REALTIME\"")
                .contains("\"sessionId\":\"openai-call-1\"");
    }
}
