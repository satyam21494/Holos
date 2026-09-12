package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BillingReconciliationServiceTest {

    private final RazorpayGatewayPort gateway = mock(RazorpayGatewayPort.class);
    private final BillingPaymentEventRepository paymentEventRepository = mock(BillingPaymentEventRepository.class);
    private final BillingInvoiceRepository invoiceRepository = mock(BillingInvoiceRepository.class);
    private final BillingRefundRepository refundRepository = mock(BillingRefundRepository.class);
    private final BillingReconciliationService service =
            new BillingReconciliationService(gateway, paymentEventRepository, invoiceRepository, refundRepository);

    private static final Instant FROM = Instant.parse("2026-08-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-08-08T00:00:00Z");

    @Test
    void aMatchingPaymentWithNoRefundProducesNoDiscrepancy() {
        BillingPaymentEvent matched = new BillingPaymentEvent("recon-tenant", null, "RAZORPAY", "pay_match", 50000L,
                BillingPaymentStatus.SUCCEEDED, null, null);
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_match", "order_1", null, 50000L, "INR", "captured", "upi", 0, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_match")).thenReturn(Optional.of(matched));
        when(invoiceRepository.findByRazorpayPaymentId("pay_match")).thenReturn(Optional.empty());

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.totalRazorpayPaymentsChecked()).isEqualTo(1);
        assertThat(report.discrepancies()).isEmpty();
    }

    @Test
    void aPaymentNotYetCapturedIsSkippedEntirely() {
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_pending", null, null, 50000L, "INR", "authorized", "card", 0, Instant.now())));

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).isEmpty();
    }

    @Test
    void aCapturedPaymentWithNoLocalRecordAtAllIsFlaggedMissingLocally() {
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_orphan", null, null, 75000L, "INR", "captured", "netbanking", 0, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_orphan")).thenReturn(Optional.empty());
        when(invoiceRepository.findByRazorpayPaymentId("pay_orphan")).thenReturn(Optional.empty());

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).hasSize(1);
        BillingReconciliationDiscrepancy discrepancy = report.discrepancies().get(0);
        assertThat(discrepancy.type()).isEqualTo(BillingReconciliationDiscrepancyType.MISSING_LOCALLY);
        assertThat(discrepancy.razorpayPaymentId()).isEqualTo("pay_orphan");
        assertThat(discrepancy.tenantId()).isNull();
    }

    @Test
    void anAmountThatDoesNotMatchTheLocalRecordIsFlagged() {
        BillingPaymentEvent mismatched = new BillingPaymentEvent("recon-tenant-2", null, "RAZORPAY", "pay_mismatch", 40000L,
                BillingPaymentStatus.SUCCEEDED, null, null);
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_mismatch", null, null, 50000L, "INR", "captured", "card", 0, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_mismatch")).thenReturn(Optional.of(mismatched));
        when(invoiceRepository.findByRazorpayPaymentId("pay_mismatch")).thenReturn(Optional.empty());

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).hasSize(1);
        BillingReconciliationDiscrepancy discrepancy = report.discrepancies().get(0);
        assertThat(discrepancy.type()).isEqualTo(BillingReconciliationDiscrepancyType.AMOUNT_MISMATCH);
        assertThat(discrepancy.tenantId()).isEqualTo("recon-tenant-2");
        assertThat(discrepancy.razorpayAmountPaise()).isEqualTo(50000L);
        assertThat(discrepancy.localAmountPaise()).isEqualTo(40000L);
    }

    @Test
    void aRefundRazorpayShowsWithNoLocalRefundRowIsFlaggedUnrecorded() {
        BillingPaymentEvent event = new BillingPaymentEvent("recon-tenant-3", null, "RAZORPAY", "pay_refunded", 50000L,
                BillingPaymentStatus.SUCCEEDED, null, null);
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_refunded", null, null, 50000L, "INR", "refunded", "card", 20000L, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_refunded")).thenReturn(Optional.of(event));
        when(invoiceRepository.findByRazorpayPaymentId("pay_refunded")).thenReturn(Optional.empty());
        when(refundRepository.findByRazorpayPaymentId("pay_refunded")).thenReturn(List.of());

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).hasSize(1);
        assertThat(report.discrepancies().get(0).type()).isEqualTo(BillingReconciliationDiscrepancyType.UNRECORDED_REFUND);
    }

    @Test
    void aRefundThatMatchesALocalRefundRowProducesNoDiscrepancy() {
        BillingPaymentEvent event = new BillingPaymentEvent("recon-tenant-4", null, "RAZORPAY", "pay_refunded_ok", 50000L,
                BillingPaymentStatus.SUCCEEDED, null, null);
        BillingRefund refund = new BillingRefund("recon-tenant-4", null, "pay_refunded_ok", "rfnd_1", 20000L,
                "customer request", BillingRefundStatus.SUCCEEDED, "admin@example.com");
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_refunded_ok", null, null, 50000L, "INR", "refunded", "card", 20000L, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_refunded_ok")).thenReturn(Optional.of(event));
        when(invoiceRepository.findByRazorpayPaymentId("pay_refunded_ok")).thenReturn(Optional.empty());
        when(refundRepository.findByRazorpayPaymentId("pay_refunded_ok")).thenReturn(List.of(refund));

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).isEmpty();
    }

    @Test
    void failedRefundDoesNotHideAnUnrecordedProviderRefund() {
        BillingPaymentEvent event = new BillingPaymentEvent("tenant", null, "RAZORPAY", "pay_failed_refund", 50000L,
                BillingPaymentStatus.SUCCEEDED, null, null);
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_failed_refund", null, null, 50000L, "INR", "refunded", "card", 20000L, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_failed_refund")).thenReturn(Optional.of(event));
        when(refundRepository.findByRazorpayPaymentId("pay_failed_refund")).thenReturn(List.of(
                new BillingRefund("tenant", null, "pay_failed_refund", null, 20000L, "failed", BillingRefundStatus.FAILED, "admin")));
        assertThat(service.reconcile(FROM, TO).discrepancies()).anySatisfy(discrepancy -> {
            assertThat(discrepancy.type()).isEqualTo(BillingReconciliationDiscrepancyType.UNRECORDED_REFUND);
            assertThat(discrepancy.localAmountPaise()).isZero();
        });
    }

    @Test
    void aPaymentFoundOnlyViaTheInvoiceLinkStillReconciles() {
        BillingInvoice invoice = new BillingInvoice("recon-tenant-5", Instant.parse("2026-08-01T00:00:00Z"),
                Instant.parse("2026-08-31T23:59:59Z"), 499900L, 89982L, "INR", "inv_1", "https://rzp.io/i/1",
                BillingInvoiceStatus.ISSUED);
        when(gateway.listPayments(FROM, TO)).thenReturn(List.of(
                new RazorpayPaymentRecord("pay_via_invoice", null, "inv_1", 589882L, "INR", "captured", "upi", 0, Instant.now())));
        when(paymentEventRepository.findByProviderPaymentId("pay_via_invoice")).thenReturn(Optional.empty());
        when(invoiceRepository.findByRazorpayPaymentId("pay_via_invoice")).thenReturn(Optional.of(invoice));

        BillingReconciliationReport report = service.reconcile(FROM, TO);

        assertThat(report.discrepancies()).isEmpty();
    }
}
