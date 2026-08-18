package com.holos.signup;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SignupApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void signupCreatesATenantAFirstApiKeyAndAFreeBillingAccountInOneCall() throws Exception {
        String tenant = "signup-api-happy-path";
        SignupRequest request = new SignupRequest(tenant, "Signup Test Co", IndustryType.HEALTHCARE, "owner@signuptest.example");

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenant.tenantId", Matchers.is(tenant)))
                .andExpect(jsonPath("$.tenant.status", Matchers.is("ACTIVE")))
                .andExpect(jsonPath("$.apiKey", Matchers.startsWith("hlk_")))
                .andExpect(jsonPath("$.billingAccount.plan", Matchers.is("FREE")))
                .andExpect(jsonPath("$.billingAccount.status", Matchers.is("ACTIVE")));

        mockMvc.perform(get("/api/v1/platform/tenants/" + tenant))
                .andExpect(status().isOk());
    }

    @Test
    void signingUpTheSameTenantIdTwiceFails() throws Exception {
        String tenant = "signup-api-duplicate";
        SignupRequest request = new SignupRequest(tenant, "Dup Co", IndustryType.RETAIL, "owner@dup.example");

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anInvalidTenantIdIsRejectedBeforeAnythingIsCreated() throws Exception {
        SignupRequest request = new SignupRequest("Not Valid!", "Bad Co", IndustryType.RETAIL, "owner@bad.example");

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
