package com.holos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class VoiceCallControllerConferenceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsDialConferenceTwimlNamingTheGivenConference() throws Exception {
        mockMvc.perform(post("/voice/twilio/conference/conf-CA123"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/xml;charset=UTF-8"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "<Conference>conf-CA123</Conference>")));
    }
}
