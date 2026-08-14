package com.bankvoiceagent.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.card.CardBlockRepository;
import com.bankvoiceagent.card.CardBlockRequest;
import com.bankvoiceagent.card.CardBlockResponse;
import com.bankvoiceagent.card.CardBlockWorkflowService;
import com.bankvoiceagent.dashboard.DashboardService;
import com.bankvoiceagent.dashboard.DashboardSummary;
import com.bankvoiceagent.tenant.context.TenantAccessSource;
import com.bankvoiceagent.tenant.context.TenantContext;
import com.bankvoiceagent.tenant.context.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * F3/F4: banking workflow rows previously carried no tenant, and the dashboard read every tenant's
 * rows. These assert that a case is attributed to the bound tenant and that a tenant-scoped
 * dashboard cannot see another tenant's cases.
 */
@SpringBootTest
class FinancialWorkflowTenantIsolationTest {

    @Autowired
    private CardBlockWorkflowService cardBlockWorkflowService;

    @Autowired
    private CardBlockRepository cardBlockRepository;

    @Autowired
    private DashboardService dashboardService;

    @AfterEach
    void clearTenantContext() {
        TenantContextHolder.clear();
    }

    @Test
    void cardBlockCaseIsAttributedToTheBoundTenant() {
        bind("acme-bank");

        CardBlockResponse response = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust-tenant-1",
                "auth-session-1",
                "call-tenant-1",
                "Lost card"
        ));

        assertThat(cardBlockRepository.findByCaseId(response.caseId()))
                .get()
                .extracting(caseRecord -> caseRecord.getTenantId())
                .isEqualTo("acme-bank");
    }

    @Test
    void oneTenantsCaseIsNotVisibleToAnother() {
        bind("first-bank");
        CardBlockResponse first = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust-first", "auth-first", "call-first", "Lost card"
        ));

        bind("second-bank");
        CardBlockResponse second = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust-second", "auth-second", "call-second", "Stolen card"
        ));

        assertThat(cardBlockRepository.findByCaseIdAndTenantId(first.caseId(), "second-bank")).isEmpty();
        assertThat(cardBlockRepository.findByCaseIdAndTenantId(second.caseId(), "second-bank")).isPresent();
    }

    @Test
    void tenantDashboardOnlyReportsItsOwnCases() {
        bind("alpha-bank");
        cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust-alpha", "auth-alpha", "call-alpha", "Lost card"
        ));

        bind("beta-bank");
        cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust-beta", "auth-beta", "call-beta", "Lost card"
        ));

        DashboardSummary alpha = dashboardService.summaryFor("alpha-bank");
        assertThat(alpha.blockedCardCaseRows())
                .isNotEmpty()
                .allSatisfy(row -> assertThat(row.customerId()).isEqualTo("cust-alpha"));

        DashboardSummary beta = dashboardService.summaryFor("beta-bank");
        assertThat(beta.blockedCardCaseRows())
                .isNotEmpty()
                .allSatisfy(row -> assertThat(row.customerId()).isEqualTo("cust-beta"));
    }

    private void bind(String tenantId) {
        TenantContextHolder.set(new TenantContext(tenantId, TenantAccessSource.SECURITY_DISABLED));
    }
}
