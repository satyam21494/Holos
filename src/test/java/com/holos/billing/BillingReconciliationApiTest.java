package com.holos.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** {@code @WithMockUser(roles = "ADMIN")} required despite {@code agent.security.enabled=false} in
 * the test profile -- that flag only relaxes the HTTP-level filter chain, not the separate
 * {@code @PreAuthorize} method-security layer, the same real gap {@code ComplianceApiTest}
 * documents for its own admin endpoints. Under the default mock Razorpay gateway there is nothing
 * real to reconcile against -- see {@link BillingReconciliationService}'s own javadoc for why an
 * empty result here is the correct, honest one, not a broken test. */
@SpringBootTest
@AutoConfigureMockMvc
class BillingReconciliationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void reconciliationUnderTheDefaultMockGatewayReportsZeroPaymentsCheckedAndNoDiscrepancies() throws Exception {
        mockMvc.perform(get("/api/v1/admin/billing/reconciliation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRazorpayPaymentsChecked").value(0))
                .andExpect(jsonPath("$.discrepancies").isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void aLookbackOutsideTheAllowedRangeIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/admin/billing/reconciliation").param("lookbackDays", "365"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnauthenticatedRequestIsDenied() throws Exception {
        mockMvc.perform(get("/api/v1/admin/billing/reconciliation"))
                .andExpect(status().isForbidden());
    }
}
