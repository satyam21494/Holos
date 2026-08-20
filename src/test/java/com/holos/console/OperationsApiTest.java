package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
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
 * The operations console — calls, quality, campaigns and billing, four surfaces that together held
 * ~21 endpoints and no UI at all.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OperationsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheOperationsPageWithAllFourSurfaces() throws Exception {
        mockMvc.perform(get("/operations"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/operations.html"));

        String page = mockMvc.perform(get("/operations.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/operations.js")
                // An operations console is for exception handling; the attention strip is the
                // reason this page is not just four tables.
                .contains("Needs attention")
                .contains("data-tab=\"calls\"")
                .contains("data-tab=\"quality\"")
                .contains("data-tab=\"campaigns\"")
                .contains("data-tab=\"billing\"");
    }

    @Test
    void theOperationsScriptCallsOnlyRealEndpoints() throws Exception {
        String script = mockMvc.perform(get("/assets/operations.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(script)
                .contains("/calls?page=")
                .contains("/transcript")
                .contains("/qa/portfolio")
                .contains("/campaigns")
                .contains("/billing/account")
                .contains("/billing/invoices");
    }

    /**
     * Regression for a gap found while building this page: {@code CampaignController} offered only
     * get-by-id, and {@code CampaignRepository} had no {@code findByTenantId} at all — so a tenant
     * could create campaigns and then never discover the ids every other campaign endpoint is
     * addressed by. Listing was impossible from any client, not merely un-built in the UI.
     */
    @Test
    void aTenantCanListTheirOwnCampaigns() throws Exception {
        String tenant = "ops-api-campaign-list";

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Bill reminder","phoneNumbers":["+15551110001"],"maxConcurrentCalls":2}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Bill reminder"))
                .andExpect(jsonPath("$[0].id").isNumber());
    }

    /** A tenant must never see another tenant's campaigns in their own list. */
    @Test
    void theCampaignListIsScopedToTheTenant() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/ops-api-campaign-owner/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Owner campaign","phoneNumbers":["+15551110001"],"maxConcurrentCalls":1}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/ops-api-campaign-other/campaigns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
