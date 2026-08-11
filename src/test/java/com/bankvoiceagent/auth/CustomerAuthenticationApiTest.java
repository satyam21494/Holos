package com.bankvoiceagent.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerAuthenticationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void completesSecureOtpSessionWithoutReturningOtpSecret() throws Exception {
        JsonNode started = json(mockMvc.perform(post("/api/v1/customer-auth/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "callSessionId": "auth-api-otp",
                                  "callerPhoneNumber": "+919876543210",
                                  "deviceId": "browser-device-1001",
                                  "channel": "BROWSER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());
        String authenticationId = started.path("authenticationId").asText();

        String challengeBody = mockMvc.perform(post(
                        "/api/v1/customer-auth/sessions/{authenticationId}/otp/challenges",
                        authenticationId
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"purpose": "BALANCE_INQUIRY"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(challengeBody)
                .contains("\"status\":\"OTP_SENT\"")
                .contains("\"maskedOtpDestination\":\"******4567\"")
                .doesNotContain("\"otpCode\"");

        String verifiedBody = mockMvc.perform(post(
                        "/api/v1/customer-auth/sessions/{authenticationId}/otp/verifications",
                        authenticationId
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"otpCode": "654321"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(verifiedBody)
                .contains("\"status\":\"VERIFIED\"")
                .contains("\"verifiedMethod\":\"OTP\"")
                .doesNotContain("\"otpCode\"");

        mockMvc.perform(get(
                        "/api/v1/customer-auth/sessions/{authenticationId}",
                        authenticationId
                ))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsMalformedOtpBeforeCallingProvider() throws Exception {
        JsonNode started = json(mockMvc.perform(post("/api/v1/customer-auth/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "callSessionId": "auth-api-invalid-otp",
                                  "callerPhoneNumber": "+919999998888",
                                  "channel": "BROWSER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString());

        mockMvc.perform(post(
                        "/api/v1/customer-auth/sessions/{authenticationId}/otp/verifications",
                        started.path("authenticationId").asText()
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"otpCode": "12ab"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownCallerRequiresHumanAuthentication() throws Exception {
        String body = mockMvc.perform(post("/api/v1/customer-auth/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "callSessionId": "auth-api-unknown",
                                  "callerPhoneNumber": "unknown",
                                  "channel": "TWILIO"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("\"kycStatus\":\"UNKNOWN\"")
                .contains("\"requiredMethod\":\"HUMAN\"")
                .contains("\"status\":\"ESCALATED\"");
    }

    private JsonNode json(String value) throws Exception {
        return objectMapper.readTree(value);
    }
}
