package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.metering.UsageComponent;
import com.holos.metering.UsageComponentTotal;
import com.holos.metering.UsageLedgerQueryService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BillingInvoiceServiceTest {

    private final BillingInvoiceRepository invoiceRepository = mock(BillingInvoiceRepository.class);
    private final TenantBillingAccountRepository accountRepository = mock(TenantBillingAccountRepository.class);
    private final RazorpayGatewayPort gateway = mock(RazorpayGatewayPort.class);
    private final UsageLedgerQueryService usageLedgerQueryService = mock(UsageLedgerQueryService.class);
    private final BillingOverageRepository overageRepository = mock(BillingOverageRepository.class);
    private final org.springframework.context.ApplicationEventPublisher eventPublisher =
            mock(org.springframework.context.ApplicationEventPublisher.class);
    private final BillingInvoiceService service = new BillingInvoiceService(
            invoiceRepository, accountRepository, gateway, usageLedgerQueryService, overageRepository, eventPublisher);

    @Test
    void generatingWithoutABillingAccountFails() {
        when(accountRepository.findByTenantId("billing-inv-no-account")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generateInvoice(
                "billing-inv-no-account", Instant.EPOCH, Instant.now(), 100L, "INR", "desc"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void generatingAttachesTheRealUsageBreakdownAsInvoiceNotes() {
        TenantBillingAccount account = new TenantBillingAccount("billing-inv-usage", BillingPlan.STARTER, "cust_1");
        Instant periodStart = Instant.parse("2026-08-01T00:00:00Z");
        Instant periodEnd = Instant.parse("2026-08-31T23:59:59Z");
        when(accountRepository.findByTenantId("billing-inv-usage")).thenReturn(Optional.of(account));
        when(usageLedgerQueryService.breakdownForPeriod("billing-inv-usage", periodStart, periodEnd))
                .thenReturn(List.of(
                        new UsageComponentTotal(UsageComponent.STT, new BigDecimal("120.500000"), "min"),
                        new UsageComponentTotal(UsageComponent.LLM, new BigDecimal("4200"), "tokens")
                ));
        when(gateway.createInvoice(eq("cust_1"), anyString(), anyLong(), anyString(), anyString()))
                .thenReturn(new RazorpayInvoiceResult("inv_1", "https://rzp.io/i/abc"));
        when(invoiceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BillingInvoice invoice = service.generateInvoice(
                "billing-inv-usage", periodStart, periodEnd, 499900L, "INR", "August 2026 subscription");

        assertThat(invoice.getRazorpayInvoiceId()).isEqualTo("inv_1");
        assertThat(invoice.getStatus()).isEqualTo(BillingInvoiceStatus.ISSUED);
        // 18% GST on top of the base amount -- BillingTaxPolicy, not a caller-supplied figure.
        assertThat(invoice.getAmountPaise()).isEqualTo(499900L);
        assertThat(invoice.getTaxPaise()).isEqualTo(89982L);
        assertThat(invoice.getTotalAmountPaise()).isEqualTo(589882L);
        verify(gateway).createInvoice(
                eq("cust_1"), eq("August 2026 subscription"), eq(589882L), eq("INR"),
                eq("STT: 120.500000 min; LLM: 4200 tokens")
        );
    }

    @Test
    void generatingWithNoUsageRecordedStillSucceedsWithAnHonestNote() {
        TenantBillingAccount account = new TenantBillingAccount("billing-inv-empty", BillingPlan.FREE, null);
        when(accountRepository.findByTenantId("billing-inv-empty")).thenReturn(Optional.of(account));
        when(usageLedgerQueryService.breakdownForPeriod(eq("billing-inv-empty"), any(), any())).thenReturn(List.of());
        when(gateway.createInvoice(any(), anyString(), anyLong(), anyString(), anyString()))
                .thenReturn(new RazorpayInvoiceResult(null, null));
        when(invoiceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.generateInvoice("billing-inv-empty", Instant.EPOCH, Instant.now(), 0L, "INR", "Free tier");

        verify(gateway).createInvoice(eq(null), eq("Free tier"), eq(0L), eq("INR"), eq("No metered usage recorded for this period."));
    }

    @Test
    void aGatewayFailureIsPersistedAsAFailedInvoiceRatherThanThrown() {
        TenantBillingAccount account = new TenantBillingAccount("billing-inv-failure", BillingPlan.STARTER, "cust_2");
        when(accountRepository.findByTenantId("billing-inv-failure")).thenReturn(Optional.of(account));
        when(usageLedgerQueryService.breakdownForPeriod(eq("billing-inv-failure"), any(), any())).thenReturn(List.of());
        when(gateway.createInvoice(any(), anyString(), anyLong(), anyString(), anyString()))
                .thenThrow(new RazorpayApiException(400, "Razorpay call failed: invalid customer"));
        when(invoiceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BillingInvoice invoice = service.generateInvoice(
                "billing-inv-failure", Instant.EPOCH, Instant.now(), 100L, "INR", "desc");

        assertThat(invoice.getStatus()).isEqualTo(BillingInvoiceStatus.FAILED);
        assertThat(invoice.getRazorpayInvoiceId()).isNull();
    }
}
