package com.bankvoiceagent.industry;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class IndustryWorkflowApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsTenantScopedRequestsForEveryNonFinancialIndustry() throws Exception {
        List<IndustryCase> cases = List.of(
                new IndustryCase("healthcare", "HEALTHCARE", "appointment_book"),
                new IndustryCase("city-hotels", "HOTELS", "reservation_book"),
                new IndustryCase("safe-insure", "INSURANCE", "claim_intake"),
                new IndustryCase("green-table", "RESTAURANTS", "reservation_book"),
                new IndustryCase("north-retail", "RETAIL", "return_request"),
                new IndustryCase("connect-mobile", "TELECOM", "outage_status"),
                new IndustryCase("metro-water", "UTILITIES", "service_request")
        );

        for (IndustryCase industryCase : cases) {
            onboard(industryCase);
            mockMvc.perform(post("/api/v1/tenants/{tenantId}/{slug}/requests", industryCase.tenantId(), slug(industryCase.industry()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "workflowKey": "%s",
                                      "customerReference": "opaque-customer-1001",
                                      "summary": "A tenant-scoped workflow request",
                                      "externalReference": "external-1001"
                                    }
                                    """.formatted(industryCase.workflowKey())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tenantId", is(industryCase.tenantId())))
                    .andExpect(jsonPath("$.industry", is(industryCase.industry())))
                    .andExpect(jsonPath("$.workflowKey", is(industryCase.workflowKey())))
                    .andExpect(jsonPath("$.status", is("OPEN")));

            mockMvc.perform(get("/api/v1/tenants/{tenantId}/{slug}/requests", industryCase.tenantId(), slug(industryCase.industry())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)));
        }
    }

    @Test
    void rejectsAWorkflowThatDoesNotBelongToTheTenantIndustry() throws Exception {
        IndustryCase hotels = new IndustryCase("single-hotel", "HOTELS", "reservation_book");
        onboard(hotels);

        mockMvc.perform(post("/api/v1/tenants/{tenantId}/hotels/requests", hotels.tenantId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workflowKey": "outage_status",
                                  "customerReference": "opaque-customer-1001",
                                  "summary": "This workflow belongs to telecom"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private void onboard(IndustryCase industryCase) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantId": "%s",
                                  "displayName": "%s",
                                  "industry": "%s",
                                  "timezone": "Asia/Kolkata",
                                  "defaultLanguage": "en-IN"
                                }
                                """.formatted(industryCase.tenantId(), industryCase.tenantId(), industryCase.industry())))
                .andExpect(status().isCreated());
    }

    private String slug(String industry) {
        return industry.toLowerCase().replace('_', '-');
    }

    private record IndustryCase(String tenantId, String industry, String workflowKey) {
    }
}
