package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.observability.OperationalMetrics;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BillingRefundServiceTest {

    private final RazorpayGatewayPort gateway = mock(RazorpayGatewayPort.class);
    private final BillingRefundRepository refundRepository = mock(BillingRefundRepository.class);
    private final BillingPaymentEventRepository paymentEventRepository = mock(BillingPaymentEventRepository.class);
    private final OperationalMetrics operationalMetrics = mock(OperationalMetrics.class);
    private final BillingRefundService service =
            new BillingRefundService(gateway, refundRepository, paymentEventRepository, operationalMetrics);

    private BillingPaymentEvent succeededEvent(long amountPaise) {
        return new BillingPaymentEvent("refund-tenant", null, "RAZORPAY", "pay_refund_1", amountPaise,
                BillingPaymentStatus.SUCCEEDED, null, null);
    }

    @Test
    void refundingAnUnknownPaymentEventFails() {
        when(paymentEventRepository.findByIdAndTenantId(99L, "refund-tenant")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.refund("refund-tenant",
                new RefundPaymentRequest(99L, null, "customer request"), "admin@example.com"))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class);
    }

    @Test
    void refundingANonSucceededPaymentIsRejected() {
        BillingPaymentEvent event = new BillingPaymentEvent("refund-tenant", null, "RAZORPAY", "pay_x", 10000L,
                BillingPaymentStatus.FAILED, "SIGNATURE_MISMATCH", "bad sig");
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.refund("refund-tenant",
                new RefundPaymentRequest(1L, null, "customer request"), "admin@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SUCCEEDED");
    }

    @Test
    void refundingMoreThanTheOriginalAmountIsRejected() {
        BillingPaymentEvent event = succeededEvent(10000L);
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.refund("refund-tenant",
                new RefundPaymentRequest(1L, 20000L, "too much"), "admin@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and the original payment amount");
    }

    @Test
    void aFullRefundAgainstTheMockGatewayFailsLoudlyRatherThanRecordingAFabricatedSuccess() {
        BillingPaymentEvent event = succeededEvent(10000L);
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));
        when(gateway.refundPayment(eq("pay_refund_1"), eq(10000L), anyString()))
                .thenReturn(new RazorpayRefundResult(null, 10000L, "mock"));

        assertThatThrownBy(() -> service.refund("refund-tenant",
                new RefundPaymentRequest(1L, null, "customer request"), "admin@example.com"))
                .isInstanceOf(CheckoutProviderNotConfiguredException.class);
    }

    @Test
    void aSuccessfulRefundIsRecordedAgainstTheFullAmountWhenNoneIsSpecified() {
        BillingPaymentEvent event = succeededEvent(10000L);
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));
        when(gateway.refundPayment(eq("pay_refund_1"), eq(10000L), anyString()))
                .thenReturn(new RazorpayRefundResult("rfnd_1", 10000L, "processed"));
        when(refundRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BillingRefund refund = service.refund("refund-tenant",
                new RefundPaymentRequest(1L, null, "customer request"), "admin@example.com");

        assertThat(refund.getStatus()).isEqualTo(BillingRefundStatus.SUCCEEDED);
        assertThat(refund.getAmountPaise()).isEqualTo(10000L);
        assertThat(refund.getRazorpayRefundId()).isEqualTo("rfnd_1");
        assertThat(refund.getRequestedBy()).isEqualTo("admin@example.com");
    }

    @Test
    void aPartialRefundOnlyRefundsTheRequestedAmount() {
        BillingPaymentEvent event = succeededEvent(10000L);
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));
        when(gateway.refundPayment(eq("pay_refund_1"), eq(4000L), anyString()))
                .thenReturn(new RazorpayRefundResult("rfnd_2", 4000L, "processed"));
        when(refundRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BillingRefund refund = service.refund("refund-tenant",
                new RefundPaymentRequest(1L, 4000L, "partial goodwill refund"), "admin@example.com");

        assertThat(refund.getAmountPaise()).isEqualTo(4000L);
    }

    @Test
    void aRealGatewayFailureIsRecordedAsFailedRatherThanThrown() {
        BillingPaymentEvent event = succeededEvent(10000L);
        when(paymentEventRepository.findByIdAndTenantId(1L, "refund-tenant")).thenReturn(Optional.of(event));
        when(gateway.refundPayment(eq("pay_refund_1"), anyLong(), anyString()))
                .thenThrow(new RazorpayApiException(400, "Razorpay call failed: refund already processed"));
        when(refundRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BillingRefund refund = service.refund("refund-tenant",
                new RefundPaymentRequest(1L, null, "customer request"), "admin@example.com");

        assertThat(refund.getStatus()).isEqualTo(BillingRefundStatus.FAILED);
        assertThat(refund.getRazorpayRefundId()).isNull();
    }
}
