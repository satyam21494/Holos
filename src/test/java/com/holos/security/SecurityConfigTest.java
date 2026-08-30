package com.holos.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "agent.security.enabled=true",
        "agent.security.service-api-key=test-service-key",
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
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allowsPublicHealthAndProviderWebhooks() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/voice/twilio/inbound")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("CallSid=security-test-call&From=%2B15551234567"))
                .andExpect(status().isOk());
    }

    @Test
    void allowsPublicWebsiteAssets() throws Exception {
        mockMvc.perform(get("/assets/home.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/assets/home.js"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/financial-services.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/consumer-services.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/healthcare.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/insurance.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/retail.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/utilities.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/restaurants.html"))
                .andExpect(status().isOk());
    }

    @Test
    void protectsAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/admin/dashboard")
                        .with(httpBasic("operator", "operator-pass")))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin/dashboard")
                        .with(httpBasic("support", "support-pass")))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectsGraphEditor() throws Exception {
        mockMvc.perform(get("/admin/graph-editor"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/admin/graph-editor")
                        .with(httpBasic("operator", "operator-pass")))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin/graph-editor")
                        .with(httpBasic("support", "support-pass")))
                .andExpect(status().isForbidden());
    }

    /**
     * The gap the 2026-08-20 frontend audit found: the graph editor was wired to
     * {@code AgentController}'s tenant-scoped API, which {@code TENANT_ADMIN}/{@code AGENT_DESIGNER}
     * have always been able to call, but the *page* admitted only the four built-in operator
     * accounts — so the customer it was built for could never open it.
     */
    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void tenantAdminCanOpenTheGraphEditor() throws Exception {
        mockMvc.perform(get("/admin/graph-editor"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/graph-editor.html"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "AGENT_DESIGNER")
    void agentDesignerCanOpenTheGraphEditorAndConsole() throws Exception {
        mockMvc.perform(get("/graph-editor.html"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/console.html"))
                .andExpect(status().isOk());
    }

    /** The console is a tenant product surface, not an operator one — but it must still refuse
     * an authenticated principal holding no tenant role at all. */
    @Test
    void protectsTheConsole() throws Exception {
        mockMvc.perform(get("/console"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/console")
                        .with(httpBasic("support", "support-pass")))
                .andExpect(status().isForbidden());
    }

    /** Signup must stay reachable with no principal — there is none until the tenant exists. */
    @Test
    void allowsPublicSignupPage() throws Exception {
        mockMvc.perform(get("/signup"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/signup.html"))
                .andExpect(status().isOk());
    }

    /** A checkout button is, by nature, something a not-yet-authenticated visitor clicks -- same
     * reasoning as {@link #allowsPublicSignupPage}. 503, not 401/403, proves this reaches
     * CheckoutController (whose own mock-provider gate is what actually produces the 503) rather
     * than being blocked by Spring Security before it gets there. */
    @Test
    void allowsPublicCheckoutPageAndApi() throws Exception {
        mockMvc.perform(get("/checkout-demo.html"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/checkout/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountPaise\":10000,\"currency\":\"INR\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    /**
     * Regression for a live-confirmed bug: {@code telecom.html} was the one industry landing page
     * missing from the public permit list, so both it and {@code /industries/telecom} (which is
     * served by forwarding to it) returned 401 to every prospect while its eight siblings loaded.
     */
    @Test
    void allowsPublicTelecomIndustryPageLikeItsSiblings() throws Exception {
        mockMvc.perform(get("/telecom.html"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/industries/telecom"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/hotels.html"))
                .andExpect(status().isOk());
    }

    @Test
    void protectsAdminDashboardApi() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .with(httpBasic("auditor", "auditor-pass")))
                .andExpect(status().isOk());
    }

    @Test
    void protectsWorkflowApisWithRoleOrServiceApiKey() throws Exception {
        String body = """
                {
                  "customerId": "cust_1001",
                  "authenticationSessionId": "",
                  "callSessionId": "security-test-call",
                  "accountType": "SAVINGS"
                }
                """;

        mockMvc.perform(post("/api/v1/balance-inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/balance-inquiries")
                        .with(httpBasic("operator", "operator-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/balance-inquiries")
                        .with(httpBasic("support", "support-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/balance-inquiries")
                        .header("X-Service-Api-Key", "test-service-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void restrictsSwaggerAndPrometheus() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api-docs")
                        .with(httpBasic("admin", "admin-pass")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/prometheus")
                        .with(httpBasic("operator", "operator-pass")))
                .andExpect(status().isNotFound());
    }
}
