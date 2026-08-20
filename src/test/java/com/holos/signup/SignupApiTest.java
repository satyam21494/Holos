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
        SignupRequest request = new SignupRequest(tenant, "Signup Test Co", IndustryType.HEALTHCARE, "owner@signuptest.example", null, null);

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
    void signupAcceptsTheOptionalSegmentationQuestionsAndPersistsThem() throws Exception {
        String tenant = "signup-api-segmentation";
        SignupRequest request = new SignupRequest(
                tenant, "Segmented Co", IndustryType.RETAIL, "owner@segmented.example",
                com.holos.tenant.TenantPersona.AGENCY, com.holos.tenant.ExpectedCallVolume.FROM_5000_TO_20000);

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenant.persona", Matchers.is("AGENCY")))
                .andExpect(jsonPath("$.tenant.expectedMonthlyCallVolume", Matchers.is("FROM_5000_TO_20000")));
    }

    @Test
    void signupWithoutTheSegmentationQuestionsLeavesThemNull() throws Exception {
        String tenant = "signup-api-no-segmentation";
        SignupRequest request = new SignupRequest(
                tenant, "Unsegmented Co", IndustryType.RETAIL, "owner@unsegmented.example", null, null);

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenant.persona", Matchers.nullValue()))
                .andExpect(jsonPath("$.tenant.expectedMonthlyCallVolume", Matchers.nullValue()));
    }

    @Test
    void signupGrantsTheOwnerTenantAdminSoTheyAreNotLockedOutOfTheirOwnTenant() throws Exception {
        // Regression guard for the chicken-and-egg bootstrap gap: TenantUserRoleController is
        // TENANT_ADMIN-gated by design, and the only other bootstrap path
        // (TenantUserRoleAssignmentService.resolveOrBootstrap) fires solely on a first SSO login --
        // a tenant that never configures SSO had no way for its owner to ever hold any role.
        String tenant = "signup-api-owner-admin";
        String ownerEmail = "owner@signup-owner-admin.example";
        SignupRequest request = new SignupRequest(tenant, "Owner Admin Co", IndustryType.RETAIL, ownerEmail, null, null);

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subject", Matchers.is(ownerEmail)))
                .andExpect(jsonPath("$[0].role", Matchers.is("TENANT_ADMIN")));
    }

    @Test
    void signingUpTheSameTenantIdTwiceFails() throws Exception {
        String tenant = "signup-api-duplicate";
        SignupRequest request = new SignupRequest(tenant, "Dup Co", IndustryType.RETAIL, "owner@dup.example", null, null);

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
        SignupRequest request = new SignupRequest("Not Valid!", "Bad Co", IndustryType.RETAIL, "owner@bad.example", null, null);

        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
