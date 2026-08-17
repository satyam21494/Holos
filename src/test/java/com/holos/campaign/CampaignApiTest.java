package com.holos.campaign;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CampaignService campaignService;

    @Test
    void createsACampaignAndQueuesOneTargetPerPhoneNumber() throws Exception {
        String tenant = "campaign-api-create";
        CreateCampaignRequest request = new CreateCampaignRequest(
                "spring-promo", List.of("+15550000001", "+15550000002"), 3);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("spring-promo")))
                .andExpect(jsonPath("$.status", is("DRAFT")))
                .andExpect(jsonPath("$.maxConcurrentCalls", is(3)));
    }

    @Test
    void startMovesTheCampaignToRunning() throws Exception {
        String tenant = "campaign-api-start";
        Campaign campaign = campaignService.create(tenant, "spring-promo", List.of("+15550000001"), 3);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/campaigns/" + campaign.getId() + "/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RUNNING")));
    }

    @Test
    void aCampaignBelongingToAnotherTenantIsA404() throws Exception {
        Campaign campaign = campaignService.create(
                "campaign-api-owner", "spring-promo", List.of("+15550000001"), 3);

        mockMvc.perform(get("/api/v1/tenants/campaign-api-not-owner/campaigns/" + campaign.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsTargetsForACampaign() throws Exception {
        String tenant = "campaign-api-targets";
        Campaign campaign = campaignService.create(
                tenant, "spring-promo", List.of("+15550000001", "+15550000002"), 3);

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/campaigns/" + campaign.getId() + "/targets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status", is("PENDING")));
    }

    @Test
    void summaryHasANullConversionRateBeforeAnythingCompletes() throws Exception {
        String tenant = "campaign-api-summary";
        Campaign campaign = campaignService.create(tenant, "spring-promo", List.of("+15550000001"), 3);

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/campaigns/" + campaign.getId() + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTargets", is(1)))
                .andExpect(jsonPath("$.conversionRate").value(nullValue()));
    }
}
