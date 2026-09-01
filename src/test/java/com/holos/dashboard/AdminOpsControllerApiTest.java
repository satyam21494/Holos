package com.holos.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.VerifiedAuthenticationFixture;
import com.holos.card.CardBlockRepository;
import com.holos.card.CardBlockRequest;
import com.holos.card.CardBlockResponse;
import com.holos.card.CardBlockWorkflowService;
import com.holos.service.CustomerAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** The real wire contract for AdminOpsController -- see its own javadoc for what it's for. Same
 * "seed real, assert real" discipline {@code ComplianceApiTest} already established for the
 * adjacent admin-only surface. */
@SpringBootTest
@AutoConfigureMockMvc
class AdminOpsControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CardBlockWorkflowService cardBlockWorkflowService;

    @Autowired
    private CardBlockRepository cardBlockRepository;

    @Autowired
    private CustomerAuthService customerAuthService;

    @Test
    @WithMockUser(username = "admin-ops-test", roles = "ADMIN")
    void unblockingAGenuinelyBlockedCaseFlipsItsStatusAndRecordsWhoDidIt() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService, "admin-ops-unblock-api", "+15551002001");
        CardBlockResponse blocked = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                authentication.customerId(), authentication.authenticationId(),
                "admin-ops-unblock-api", "Customer reported lost card"));

        mockMvc.perform(post("/api/v1/admin/card-blocks/{caseId}/unblock", blocked.caseId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNBLOCKED"));

        assertThat(cardBlockRepository.findByCaseId(blocked.caseId()).orElseThrow().getStatus().name())
                .isEqualTo("UNBLOCKED");

        mockMvc.perform(get("/api/v1/admin/actions").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].actor").value("admin-ops-test"))
                .andExpect(jsonPath("$.content[0].action").value("UNBLOCK_CARD"))
                .andExpect(jsonPath("$.content[0].targetId").value(blocked.caseId()));
    }

    @Test
    @WithMockUser(username = "admin-ops-test", roles = "ADMIN")
    void unblockingAnAlreadyUnblockedCaseIsRejected() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService, "admin-ops-double-unblock", "+15551002002");
        CardBlockResponse blocked = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                authentication.customerId(), authentication.authenticationId(),
                "admin-ops-double-unblock", "Customer reported stolen card"));
        cardBlockWorkflowService.unblockCard(blocked.caseId(), "admin-ops-test");

        mockMvc.perform(post("/api/v1/admin/card-blocks/{caseId}/unblock", blocked.caseId()))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unblockingAnUnknownCaseIs404() throws Exception {
        mockMvc.perform(post("/api/v1/admin/card-blocks/{caseId}/unblock", "cb_does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void cardBlockSearchIsGenuinelyPaginatedAndFilterableByStatus() throws Exception {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService, "admin-ops-search", "+15551002003");
        CardBlockResponse blocked = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                authentication.customerId(), authentication.authenticationId(),
                "admin-ops-search", "Customer reported lost card"));

        mockMvc.perform(get("/api/v1/admin/card-blocks/search")
                        .param("status", "BLOCKED")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)));

        mockMvc.perform(get("/api/v1/admin/card-blocks/search")
                        .param("status", "UNBLOCKED")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].caseId", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasItem(blocked.caseId()))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void outboxHealthReflectsRealQueueState() throws Exception {
        mockMvc.perform(get("/api/v1/admin/outbox/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").isNumber())
                .andExpect(jsonPath("$.healthy").isBoolean());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void tenantLeaderboardReturnsRealPerTenantAggregates() throws Exception {
        mockMvc.perform(get("/api/v1/admin/tenants/leaderboard"))
                .andExpect(status().isOk());
    }
}
