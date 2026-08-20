package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Settings and Integrations — the last two console pages, covering the 24 endpoints that remained
 * without a UI after the operations and DLT work (API keys, roles, SSO, webhooks, CRM, custom
 * tools, post-call analysis).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SettingsIntegrationsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheSettingsPageCoveringKeysPeopleSsoAndNotifications() throws Exception {
        mockMvc.perform(get("/settings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/settings.html"));

        String page = mockMvc.perform(get("/settings.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/settings.js")
                .contains("API keys")
                .contains("Single sign-on")
                .contains("Event notifications")
                .contains("<label for=\"subject\">");
    }

    @Test
    void servesTheIntegrationsPageCoveringCrmToolsAndAnalysis() throws Exception {
        mockMvc.perform(get("/integrations"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/integrations.html"));

        String page = mockMvc.perform(get("/integrations.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/integrations.js")
                .contains("Your own tools")
                .contains("Call analysis")
                .contains("<label for=\"endpointUrl\">");
    }

    @Test
    void theScriptsCallOnlyRealEndpoints() throws Exception {
        String settings = mockMvc.perform(get("/assets/settings.js"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(settings)
                .contains("/api-keys").contains("/roles").contains("/sso/connection").contains("/webhooks");

        String integrations = mockMvc.perform(get("/assets/integrations.js"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(integrations)
                .contains("/crm/connection").contains("/custom-tools")
                .contains("/post-call-analysis/schemas").contains("/post-call-analysis/results");
    }

    /**
     * Regression for a gap found while wiring the Requests tab: the only tenant lookup was
     * {@code /api/v1/platform/tenants/{id}}, which is platform-gated — so a tenant could read their
     * own agents, calls and invoices but not the workspace record those belong to, and the console
     * had no way to learn which of the nine per-industry request endpoints applied to them.
     */
    @Test
    void aTenantCanReadTheirOwnWorkspaceProfile() throws Exception {
        String tenant = "settings-api-profile";
        mockMvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tenantId":"settings-api-profile","displayName":"Profile Co",
                         "industry":"UTILITIES","ownerEmail":"ops@profile.example"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(tenant))
                // The industry is the field the console actually needs from this.
                .andExpect(jsonPath("$.industry").value("UTILITIES"));
    }

    /** The industry request surface the Requests tab reads, end to end. */
    @Test
    void industryRequestsAreListedForTheTenantsOwnIndustry() throws Exception {
        String tenant = "settings-api-requests";
        // The workflow service requires a real, active tenant — a request cannot be raised against
        // one that was never onboarded.
        mockMvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tenantId":"settings-api-requests","displayName":"Requests Co",
                         "industry":"UTILITIES","ownerEmail":"ops@requests.example"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/utilities/requests")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"workflowKey":"outage_report","customerReference":"CUST-1001",
                         "summary":"No power since 6am","externalReference":"OUT-55"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/utilities/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].workflowKey").value("outage_report"))
                .andExpect(jsonPath("$[0].customerReference").value("CUST-1001"));
    }
}
