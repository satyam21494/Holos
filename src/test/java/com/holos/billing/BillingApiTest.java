package com.holos.billing;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BillingApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private void onboard(String tenantId) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenantId, "Billing Test Co", IndustryType.RETAIL, null, null, "owner@billingtest.example", null, null))))
                .andExpect(status().isCreated());
    }

    @Test
    void gettingAnUnknownAccountIs404() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/billing-api-unknown-account/billing/account"))
                .andExpect(status().isNotFound());
    }

    @Test
    void selectingAPlanCreatesTheAccountUnderTheMockGateway() throws Exception {
        String tenant = "billing-api-select-plan";
        onboard(tenant);

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/billing/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SelectBillingPlanRequest(BillingPlan.STARTER))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan", is("STARTER")))
                .andExpect(jsonPath("$.status", is("ACTIVE")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/account"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan", is("STARTER")));
    }

    @Test
    void generatingAnInvoiceWithoutAnAccountIs404() throws Exception {
        String tenant = "billing-api-invoice-no-account";
        onboard(tenant);
        GenerateInvoiceRequest request = new GenerateInvoiceRequest(
                Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"), 100L, "INR", "August");

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void generatingThenListingInvoicesRoundTrips() throws Exception {
        String tenant = "billing-api-invoice-roundtrip";
        onboard(tenant);
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/billing/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SelectBillingPlanRequest(BillingPlan.FREE))))
                .andExpect(status().isOk());

        GenerateInvoiceRequest request = new GenerateInvoiceRequest(
                Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"), 0L, "INR", "Free tier");
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("ISSUED")))
                .andExpect(jsonPath("$.amountPaise", is(0)));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/invoices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
