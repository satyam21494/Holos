package com.holos.provider.crm;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CrmApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void connectingReturnsAMaskedAccessTokenNeverTheRealOne() throws Exception {
        String tenant = "crm-api-connect";
        ConnectCrmRequest request = new ConnectCrmRequest(
                CrmProvider.ZOHO, "abcdefgh1234", null, "https://www.zohoapis.in", null, null);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("ZOHO")))
                .andExpect(jsonPath("$.maskedAccessToken", is("********1234")))
                .andExpect(jsonPath("$.enabled", is(true)));
    }

    @Test
    void reconnectingReplacesTheExistingConnectionRatherThanAddingASecondOne() throws Exception {
        String tenant = "crm-api-reconnect";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ConnectCrmRequest(CrmProvider.ZOHO, "zoho-token", null, "https://www.zohoapis.in", null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ConnectCrmRequest(CrmProvider.HUBSPOT, "hubspot-token", null, null, null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/crm/connection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("HUBSPOT")));
    }

    // C4 (docs/production-launch-roadmap.md): a real rotation audit trail -- the same "replace"
    // pattern proven for TenantTelephonyCredential (TenantTelephonyCredentialApiTest), applied
    // here too, since CrmConnectionService's own reconnect path had the identical gap.

    @Test
    void reconnectingStampsWhoAndWhenAndPreservesWhenFirstConnected() throws Exception {
        String tenant = "crm-api-rotation-audit";
        String firstResponse = mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ConnectCrmRequest(CrmProvider.ZOHO, "zoho-original", null,
                                        "https://www.zohoapis.in", null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rotatedAt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String originalCreatedAt = objectMapper.readTree(firstResponse).path("createdAt").asText();

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ConnectCrmRequest(CrmProvider.ZOHO, "zoho-rotated", null,
                                        "https://www.zohoapis.in", null, "ops-priya"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rotatedAt").exists())
                .andExpect(jsonPath("$.rotatedBy", is("ops-priya")))
                .andExpect(jsonPath("$.createdAt", is(originalCreatedAt)));
    }

    @Test
    void gettingAnUnknownConnectionIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/crm-api-no-connection/crm/connection"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingAnUnknownConnectionIs404() throws Exception {
        mockMvc.perform(delete("/api/v1/tenants/crm-api-no-connection/crm/connection"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createThenGetThenDeleteRoundTrips() throws Exception {
        String tenant = "crm-api-roundtrip";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/crm/connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ConnectCrmRequest(CrmProvider.SALESFORCE, "sf-token", "Phone_Number__c", "https://acme.my.salesforce.com", null, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/crm/connection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("SALESFORCE")))
                .andExpect(jsonPath("$.apiDomain", is("https://acme.my.salesforce.com")));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/crm/connection"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/crm/connection"))
                .andExpect(status().isNotFound());
    }

    @Test
    void syncSucceedsAgainstTheDefaultMockPortEvenWithNoConnectionConfigured() throws Exception {
        String tenant = "crm-api-sync-mock";
        CrmSyncRequest request = new CrmSyncRequest("+15550002222", "Jordan", "Card block completed");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/crm/sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
