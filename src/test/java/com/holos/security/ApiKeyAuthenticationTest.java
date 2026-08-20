package com.holos.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.signup.SignupRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Proves the self-serve, DB-backed key path {@link ServiceApiKeyAuthenticationFilter} now checks
 * (via {@code com.holos.apikey.ApiKeyLookup}) end to end, against a real security-enabled filter
 * chain -- not just the unit-level {@code ApiKeyServiceTest}. Security is disabled in every other
 * test's default profile ({@code src/test/resources/application.yml}), the same reason
 * {@code SecurityConfigTest} already re-enables it explicitly for its own tests.
 */
@SpringBootTest(properties = {
        "agent.security.enabled=true",
        "agent.security.users.admin.username=admin",
        "agent.security.users.admin.password={noop}admin-pass",
        "agent.security.users.support.username=support",
        "agent.security.users.support.password={noop}support-pass",
        "agent.security.users.operator.username=operator",
        "agent.security.users.operator.password={noop}operator-pass",
        "agent.security.users.auditor.username=auditor",
        "agent.security.users.auditor.password={noop}auditor-pass"
})
@AutoConfigureMockMvc
class ApiKeyAuthenticationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void aSelfServeSignupKeyAuthenticatesItsOwnTenantsRoutes() throws Exception {
        String tenant = "apikey-auth-own-tenant";
        SignupRequest signupRequest = new SignupRequest(tenant, "Api Key Co", IndustryType.FINANCIAL_SERVICES, "owner@apikeyco.example", null, null);

        String body = mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String apiKey = objectMapper.readTree(body).path("apiKey").asText();

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys")
                        .header("X-Service-Api-Key", apiKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label", org.hamcrest.Matchers.is("Signup key")));
    }

    @Test
    void aKeyCannotAuthenticateADifferentTenantsRoutes() throws Exception {
        String tenantA = "apikey-auth-tenant-a";
        String tenantB = "apikey-auth-tenant-b";
        mockMvc.perform(post("/api/v1/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new SignupRequest(tenantB, "Tenant B", IndustryType.RETAIL, "owner@tenantb.example", null, null))))
                .andExpect(status().isCreated());
        String body = mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SignupRequest(tenantA, "Tenant A", IndustryType.RETAIL, "owner@tenanta.example", null, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String tenantAKey = objectMapper.readTree(body).path("apiKey").asText();

        mockMvc.perform(get("/api/v1/tenants/" + tenantB + "/api-keys")
                        .header("X-Service-Api-Key", tenantAKey))
                .andExpect(status().isForbidden());
    }

    @Test
    void aRevokedKeyNoLongerAuthenticates() throws Exception {
        String tenant = "apikey-auth-revoked";
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SignupRequest(tenant, "Revoke Co", IndustryType.RETAIL, "owner@revoke.example", null, null))))
                .andExpect(status().isCreated());

        String issueBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/api-keys")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String plaintext = objectMapper.readTree(issueBody).path("apiKey").asText();
        long keyId = objectMapper.readTree(issueBody).path("metadata").path("id").asLong();

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys")
                        .header("X-Service-Api-Key", plaintext))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/api-keys/" + keyId)
                        .with(httpBasic("admin", "admin-pass")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys")
                        .header("X-Service-Api-Key", plaintext))
                .andExpect(status().isUnauthorized());
    }
}
