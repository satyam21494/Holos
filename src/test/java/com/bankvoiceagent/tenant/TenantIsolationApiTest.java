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
 * Tenant isolation is the load-bearing guarantee of the platform, so these run with security
 * enabled and assert that a tenant-bound credential cannot reach another tenant by editing the URL.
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
        "agent.security.tenant-api-keys.acme-hotels=acme-key",
        "agent.security.tenant-api-keys.rival-hotels=rival-key"
})
@AutoConfigureMockMvc
class TenantIsolationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void onboardTenants() throws Exception {
        onboard("acme-hotels");
        onboard("rival-hotels");
    }

    @Test
    void tenantBoundCredentialCanReachItsOwnTenant() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/acme-hotels/hotels/requests")
                        .header("X-Service-Api-Key", "acme-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/acme-hotels/hotels/requests")
                        .header("X-Service-Api-Key", "acme-key"))
                .andExpect(status().isOk());
    }

    @Test
    void tenantBoundCredentialCannotReadAnotherTenant() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/rival-hotels/hotels/requests")
                        .header("X-Service-Api-Key", "acme-key"))
                .andExpect(status().isForbidden());
    }

    @Test
    void tenantBoundCredentialCannotWriteToAnotherTenant() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/rival-hotels/hotels/requests")
                        .header("X-Service-Api-Key", "acme-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody()))
                .andExpect(status().isForbidden());
    }

    @Test
    void platformAdminMayOperateAcrossTenants() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/acme-hotels/hotels/requests")
                        .with(httpBasic("admin", "admin-pass")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/rival-hotels/hotels/requests")
                        .with(httpBasic("admin", "admin-pass")))
                .andExpect(status().isOk());
    }

    @Test
    void nonPlatformAdminWithoutTenantEntitlementIsDenied() throws Exception {
        // `support` authenticates and clears the URL-level role check, but holds no entitlement
        // for this tenant, so the tenant context resolver must still refuse it.
        mockMvc.perform(get("/api/v1/tenants/acme-hotels/hotels/requests")
                        .with(httpBasic("support", "support-pass")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedTenantRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/acme-hotels/hotels/requests"))
                .andExpect(status().isUnauthorized());
    }

    private void onboard(String tenantId) throws Exception {
        // The Spring context and H2 schema are shared across tests in this class, so onboarding is
        // idempotent: a repeat attempt returns 400 "already exists", which is fine here.
        mockMvc.perform(post("/api/v1/platform/tenants")
                .with(httpBasic("admin", "admin-pass"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "tenantId": "%s",
                          "displayName": "%s",
                          "industry": "HOTELS",
                          "timezone": "Asia/Kolkata",
                          "defaultLanguage": "en-IN"
                        }
                        """.formatted(tenantId, tenantId)));
    }

    private String requestBody() {
        return """
                {
                  "workflowKey": "reservation_book",
                  "customerReference": "opaque-customer-1001",
                  "summary": "Tenant isolation test request"
                }
                """;
    }
}
