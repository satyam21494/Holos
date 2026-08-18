package com.holos.webhook;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class WebhookApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void creatingASubscriptionReturnsTheSecretExactlyOnce() throws Exception {
        String tenant = "webhook-api-create";
        CreateWebhookSubscriptionRequest request =
                new CreateWebhookSubscriptionRequest("https://hooks.example.com/holos", "CallCompleted");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetUrl", is("https://hooks.example.com/holos")))
                .andExpect(jsonPath("$.eventTypes", hasSize(1)))
                .andExpect(jsonPath("$.eventTypes[0]", is("CallCompleted")))
                .andExpect(jsonPath("$.enabled", is(true)))
                .andExpect(jsonPath("$.secret").isNotEmpty());
    }

    @Test
    void listingSubscriptionsNeverExposesTheSecretAgain() throws Exception {
        String tenant = "webhook-api-list-no-secret";
        CreateWebhookSubscriptionRequest request =
                new CreateWebhookSubscriptionRequest("https://hooks.example.com/holos", null);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/webhooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].secret").value(nullValue()));
    }

    @Test
    void aSubscriptionWithNoEventTypesFilterMatchesEverything() throws Exception {
        String tenant = "webhook-api-all-events";
        CreateWebhookSubscriptionRequest request =
                new CreateWebhookSubscriptionRequest("https://hooks.example.com/holos", null);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventTypes", hasSize(0)));
    }

    @Test
    void deletingAnUnknownSubscriptionIs404() throws Exception {
        mockMvc.perform(delete("/api/v1/tenants/webhook-api-delete/webhooks/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aSubscriptionBelongingToAnotherTenantIsA404NotVisibleOrDeletable() throws Exception {
        String owner = "webhook-api-owner";
        String notOwner = "webhook-api-not-owner";
        CreateWebhookSubscriptionRequest request =
                new CreateWebhookSubscriptionRequest("https://hooks.example.com/holos", null);

        String body = mockMvc.perform(post("/api/v1/tenants/" + owner + "/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(body).get("id").asLong();

        mockMvc.perform(get("/api/v1/tenants/" + notOwner + "/webhooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(delete("/api/v1/tenants/" + notOwner + "/webhooks/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void createThenListThenDeleteRoundTrips() throws Exception {
        String tenant = "webhook-api-roundtrip";
        CreateWebhookSubscriptionRequest request =
                new CreateWebhookSubscriptionRequest("https://hooks.example.com/holos", null);

        String body = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/webhooks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(body).get("id").asLong();

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/webhooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(id.intValue())))
                .andExpect(jsonPath("$[0].secret").value(nullValue()));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/webhooks/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/webhooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
