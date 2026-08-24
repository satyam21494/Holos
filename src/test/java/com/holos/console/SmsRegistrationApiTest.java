package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The India SMS DLT registration page — the largest single surface the 2026-08-20 frontend audit
 * found with no UI, and a compliance blocker rather than a convenience gap: without DLT approval a
 * tenant cannot legally send commercial SMS in India at all.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SmsRegistrationApiTest {

    @BeforeAll
    static void configureCredentialEncryptionKey() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheSmsRegistrationPage() throws Exception {
        mockMvc.perform(get("/sms-registration"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sms-registration.html"));

        String page = mockMvc.perform(get("/sms-registration.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/dlt.js")
                .contains("dlt-track")
                // The page must be honest that Holos does not grant the approvals.
                .contains("approvals happen on your DLT platform");
    }

    @Test
    void theScriptCoversEveryStepOfThePipeline() throws Exception {
        String script = mockMvc.perform(get("/assets/dlt.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(script)
                .contains("/dlt-registration")
                .contains("/entity/confirm")
                .contains("/sender-id")
                .contains("/sender-id/confirm")
                .contains("/template")
                .contains("/template/confirm")
                .contains("/activate");
    }

    /**
     * Walks the real regulatory pipeline end to end. Each status past NOT_STARTED corresponds to
     * something that genuinely happens on a DLT platform, so the value of this test is that the
     * transitions hold in order and the guidance stays specific to where the tenant actually is.
     */
    @Test
    void walksTheWholeRegistrationPipeline() throws Exception {
        String tenant = "dlt-page-pipeline";
        String base = "/api/v1/tenants/" + tenant + "/dlt-registration";

        mockMvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content("""
                        {"dltPlatform":"JIO_TRUECONNECT","companyName":"Torrent Power Ltd",
                         "gstNumber":"24AAACT0000A1Z5","panNumber":"AAACT0000A",
                         "authorizedSignatoryName":"A. Sharma"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ENTITY_SUBMITTED"))
                // Guidance names the platform by the name a compliance officer recognises, and the
                // real-world action — not the HTTP call that records it.
                .andExpect(jsonPath("$.nextStepGuidance").value(org.hamcrest.Matchers.containsString("Jio TrueConnect")));

        mockMvc.perform(post(base + "/entity/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"principalEntityId\":\"110200001234567890\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTITY_APPROVED"));

        mockMvc.perform(post(base + "/sender-id").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"desiredSenderId\":\"TPOWER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENDER_ID_SUBMITTED"));

        mockMvc.perform(post(base + "/sender-id/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approvedSenderId\":\"TPOWER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENDER_ID_APPROVED"));

        mockMvc.perform(post(base + "/template").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"templateText\":\"Your bill of Rs {#var#} is due on {#var#}.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TEMPLATE_SUBMITTED"));

        mockMvc.perform(post(base + "/template/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dltTemplateId\":\"1107100000001234567\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TEMPLATE_APPROVED"));

        mockMvc.perform(post(base + "/activate").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.approvedSenderId").value("TPOWER"));
    }

    /** Guidance is what the page renders verbatim, so it must never leak the HTTP mechanics it used
     * to describe ("call POST .../entity/confirm") — that reads as nonsense next to a button. */
    @Test
    void guidanceNamesTheActionNotTheHttpCall() throws Exception {
        String tenant = "dlt-page-guidance";
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/dlt-registration")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"dltPlatform":"AIRTEL_SMARTPING","companyName":"Midway Ltd",
                         "gstNumber":"27AAACM1111B1Z9","panNumber":"AAACM1111B",
                         "authorizedSignatoryName":"R. Iyer"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nextStepGuidance").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("POST"))))
                .andExpect(jsonPath("$.nextStepGuidance").value(
                        org.hamcrest.Matchers.containsString("Airtel SmartPing")));
    }
}
