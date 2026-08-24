package com.holos.omnichannel;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class OmnichannelAndBillingApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void chatHistoryIsRedactedAndTenantScoped() throws Exception {
        String tenant = "omnichannel-api-chat";
        String otherTenant = "omnichannel-api-other";
        String sessionId = createChatSession(tenant);
        long conversationId = Long.parseLong(sessionId);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/conversations/sessions/" + conversationId + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"INBOUND","senderType":"customer","content":"My card is 4111 1111 1111 1111 and email is customer@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", is("My card is [REDACTED_CARD] and email is [REDACTED_EMAIL]")))
                .andExpect(jsonPath("$.deliveryStatus", is("RECEIVED")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/conversations/sessions/" + conversationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages", hasSize(1)))
                .andExpect(jsonPath("$.messages[0].content", is("My card is [REDACTED_CARD] and email is [REDACTED_EMAIL]")));

        mockMvc.perform(get("/api/v1/tenants/" + otherTenant + "/conversations/sessions/" + conversationId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/conversations/sessions")
                        .param("channel", "CHAT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].channel", is("CHAT")));
    }

    @Test
    void billingLimitsPaymentRecoveryAndReliabilityAreTenantScoped() throws Exception {
        String tenant = "billing-api-controls";
        onboard(tenant);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/billing/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plan\":\"STARTER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan", is("STARTER")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/limits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan", is("STARTER")))
                .andExpect(jsonPath("$.reliabilityState", is("HEALTHY")))
                .andExpect(jsonPath("$.quotas", hasSize(3)));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/limits/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metric\":\"MESSAGES\",\"quantity\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metric", is("MESSAGES")))
                .andExpect(jsonPath("$.allowed", is(true)));

        MvcResult payment = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"razorpay","providerPaymentId":"pay_demo_1","status":"FAILED","failureCode":"CARD_DECLINED","failureMessage":"The test card was declined"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("FAILED")))
                .andReturn();
        long paymentId = idFrom(payment);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/payments/" + paymentId + "/retry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RETRYING")))
                .andExpect(jsonPath("$.attemptCount", is(2)));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/payments/" + paymentId + "/resolve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RESOLVED")));

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/billing/reliability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"state\":\"READ_ONLY\",\"reason\":\"Payment recovery in progress\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state", is("READ_ONLY")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/limits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reliabilityState", is("READ_ONLY")))
                .andExpect(jsonPath("$.quotas[0].allowed", is(false)));
    }

    private String createChatSession(String tenant) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/conversations/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"channel":"CHAT","externalSessionId":"chat-demo-1","customerId":"customer-1","intent":"balance_inquiry","summary":"Customer asked for a secure balance update"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel", is("CHAT")))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("id").asText();
    }

    private void onboard(String tenant) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenant, "Billing Controls Co", IndustryType.RETAIL, null, null,
                                "owner@billing-controls.example", null, null))))
                .andExpect(status().isCreated());
    }

    private long idFrom(MvcResult result) throws Exception {
        JsonNode id = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("id");
        return id.asLong();
    }
}
