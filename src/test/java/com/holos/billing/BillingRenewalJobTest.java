package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import com.holos.tenant.TenantStatus;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** {@link BillingRenewalJob} is the real recurring-billing engine -- these tests are unit-level
 * (mocked collaborators) rather than a full Spring context, the same discipline {@link
 * BillingInvoiceServiceTest} already uses, since every dependency here is itself already covered
 * by its own tests; what's genuinely new to verify is this class's own branching (FREE vs paid,
 * cancelled vs not, and the race-guard against a concurrently-changed account). */
class BillingRenewalJobTest {

    private final TenantBillingAccountRepository accountRepository = mock(TenantBillingAccountRepository.class);
    private final BillingInvoiceService invoiceService = mock(BillingInvoiceService.class);
    private final BillingPlanChangeService planChangeService = mock(BillingPlanChangeService.class);
    private final TenantOnboardingService tenantOnboardingService = mock(TenantOnboardingService.class);
    private final BillingRenewalJob job =
            new BillingRenewalJob(accountRepository, invoiceService, planChangeService, tenantOnboardingService);

    private static TenantResponse tenant(String tenantId) {
        return new TenantResponse(tenantId, "Renewal Co", IndustryType.RETAIL, TenantStatus.ACTIVE,
                "UTC", "en-IN", "owner@renewal.example", null, null, Instant.now());
    }

    @Test
    void aFreePlanAccountJustRollsItsPeriodForwardWithNoInvoice() {
        TenantBillingAccount account = new TenantBillingAccount("renewal-free", BillingPlan.FREE, null);
        Instant oldPeriodEnd = Instant.now().minusSeconds(3600);
        account.startNewBillingPeriod(oldPeriodEnd.minusSeconds(30L * 86400));
        when(accountRepository.findByTenantId("renewal-free")).thenReturn(Optional.of(account));

        job.renewOne("renewal-free", Instant.now());

        verify(invoiceService, never()).generateSubscriptionInvoice(anyString(), any(), any());
        assertThat(account.getCurrentPeriodEnd()).isAfter(Instant.now());
    }

    @Test
    void aPaidPlanAccountGetsARealSubscriptionInvoiceAndRollsForward() {
        TenantBillingAccount account = new TenantBillingAccount("renewal-paid", BillingPlan.STARTER, "cust_1");
        Instant periodStart = Instant.now().minusSeconds(31L * 86400);
        account.startNewBillingPeriod(periodStart);
        when(accountRepository.findByTenantId("renewal-paid")).thenReturn(Optional.of(account));

        job.renewOne("renewal-paid", Instant.now());

        verify(invoiceService).generateSubscriptionInvoice(eq("renewal-paid"), eq(periodStart), any());
        assertThat(account.getCurrentPeriodEnd()).isAfter(Instant.now());
    }

    @Test
    void aCancelledAccountDowngradesToFreeInsteadOfGeneratingAnotherInvoice() {
        TenantBillingAccount account = new TenantBillingAccount("renewal-cancelled", BillingPlan.GROWTH, "cust_2");
        account.startNewBillingPeriod(Instant.now().minusSeconds(31L * 86400));
        account.scheduleCancellation();
        when(accountRepository.findByTenantId("renewal-cancelled")).thenReturn(Optional.of(account));
        when(tenantOnboardingService.get("renewal-cancelled")).thenReturn(tenant("renewal-cancelled"));
        TenantBillingAccount downgraded = new TenantBillingAccount("renewal-cancelled", BillingPlan.GROWTH, "cust_2");
        downgraded.scheduleCancellation();
        when(planChangeService.changePlan(eq("renewal-cancelled"), eq(BillingPlan.FREE), anyString(), anyString(), anyString()))
                .thenReturn(downgraded);

        job.renewOne("renewal-cancelled", Instant.now());

        verify(invoiceService, never()).generateSubscriptionInvoice(anyString(), any(), any());
        verify(planChangeService).changePlan(eq("renewal-cancelled"), eq(BillingPlan.FREE), anyString(), anyString(), anyString());
        assertThat(downgraded.isCancelAtPeriodEnd()).isFalse();
        assertThat(downgraded.getCurrentPeriodEnd()).isAfter(Instant.now());
    }

    @Test
    void anAccountWhoseCycleHasNotActuallyEndedIsSkipped() {
        TenantBillingAccount account = new TenantBillingAccount("renewal-not-due", BillingPlan.STARTER, "cust_3");
        Instant now = Instant.now();
        account.startNewBillingPeriod(now); // ends 30 days from now -- not due
        when(accountRepository.findByTenantId("renewal-not-due")).thenReturn(Optional.of(account));

        job.renewOne("renewal-not-due", now);

        verify(invoiceService, never()).generateSubscriptionInvoice(anyString(), any(), any());
        verify(planChangeService, never()).changePlan(anyString(), any(), anyString(), anyString(), anyString());
    }

    @Test
    void sweepProcessesEveryDueAccountAndIsolatesOneFailureFromTheRest() {
        TenantBillingAccount ok = new TenantBillingAccount("renewal-sweep-ok", BillingPlan.FREE, null);
        ok.startNewBillingPeriod(Instant.now().minusSeconds(31L * 86400));
        TenantBillingAccount broken = new TenantBillingAccount("renewal-sweep-broken", BillingPlan.STARTER, "cust_4");
        broken.startNewBillingPeriod(Instant.now().minusSeconds(31L * 86400));

        when(accountRepository.findByCurrentPeriodEndBefore(any())).thenReturn(java.util.List.of(ok, broken));
        when(accountRepository.findByTenantId("renewal-sweep-ok")).thenReturn(Optional.of(ok));
        when(accountRepository.findByTenantId("renewal-sweep-broken")).thenReturn(Optional.of(broken));
        // Simulate a real failure generating the invoice for the broken tenant.
        org.mockito.Mockito.doThrow(new RuntimeException("Razorpay down"))
                .when(invoiceService).generateSubscriptionInvoice(eq("renewal-sweep-broken"), any(), any());

        job.sweep();

        // The healthy tenant's own renewal still completed despite the other one throwing.
        assertThat(ok.getCurrentPeriodEnd()).isAfter(Instant.now());
    }
}
