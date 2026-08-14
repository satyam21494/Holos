package com.bankvoiceagent.tenant;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Session ids are caller-supplied and the AI session routes carry no {@code tenantId} path variable,
 * so the tenant context interceptor cannot protect them. These assert that a tenant credential
 * cannot reach another tenant's live session by naming its id.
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
        "agent.security.users.auditor.password={noop}auditor-pass",
        "agent.security.tenant-api-keys.alpha-bank=alpha-key",
        "agent.security.tenant-api-keys.beta-bank=beta-key"
})
@AutoConfigureMockMvc
class SessionTenantIsolationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void onboardTenants() throws Exception {
        onboard("alpha-bank");
        onboard("beta-bank");
    }

    @Test
    void aTenantCredentialCannotDriveAnotherTenantsLiveSession() throws Exception {
        startSession("alpha-session-1", "alpha-bank", "alpha-key");

        mockMvc.perform(post("/api/v1/ai/sessions/alpha-session-1/turns")
                        .header("X-Service-Api-Key", "beta-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"what is my balance\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aTenantCredentialCannotReadAnotherTenantsConversationMemory() throws Exception {
        startSession("alpha-session-2", "alpha-bank", "alpha-key");

        mockMvc.perform(get("/api/v1/ai/sessions/alpha-session-2/memory")
                        .header("X-Service-Api-Key", "beta-key"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aTenantCredentialCannotSubmitAnOtpIntoAnotherTenantsSession() throws Exception {
        startSession("alpha-session-3", "alpha-bank", "alpha-key");

        mockMvc.perform(post("/api/v1/ai/sessions/alpha-session-3/secure-otp")
                        .header("X-Service-Api-Key", "beta-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"otpCode\":\"654321\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aTenantCredentialCanStillDriveItsOwnSession() throws Exception {
        startSession("alpha-session-4", "alpha-bank", "alpha-key");

        mockMvc.perform(post("/api/v1/ai/sessions/alpha-session-4/turns")
                        .header("X-Service-Api-Key", "alpha-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"hello\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void startingASessionWithoutANamedTenantIsRefusedWhenSecurityIsEnabled() throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .header("X-Service-Api-Key", "alpha-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"no-tenant-1\",\"callerPhoneNumber\":\"+15551234567\"}"))
                .andExpect(status().isForbidden());
    }

    private void startSession(String sessionId, String tenantId, String apiKey) throws Exception {
        mockMvc.perform(post("/api/v1/ai/sessions")
                        .header("X-Service-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "%s",
                                  "callerPhoneNumber": "+15551234567",
                                  "tenantId": "%s"
                                }
                                """.formatted(sessionId, tenantId)))
                .andExpect(status().isOk());
    }

    private void onboard(String tenantId) throws Exception {
        // Idempotent: the Spring context and H2 schema are shared across tests in this class.
        mockMvc.perform(post("/api/v1/platform/tenants")
                .with(httpBasic("admin", "admin-pass"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "tenantId": "%s",
                          "displayName": "%s",
                          "industry": "FINANCIAL_SERVICES",
                          "timezone": "Asia/Kolkata",
                          "defaultLanguage": "en-IN"
                        }
                        """.formatted(tenantId, tenantId)));
    }
}
