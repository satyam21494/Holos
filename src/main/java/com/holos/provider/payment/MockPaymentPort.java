package com.holos.provider.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link PaymentPort}: always fails closed rather than pretending to succeed. Unlike the
 * other mocks in this codebase, a payment silently "succeeding" against nothing would be actively
 * dangerous — a customer must never be told a bill was paid when no money moved. Real adapters
 * (Razorpay + BBPS for India, Stripe for Global) are Stage 8 work.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.payment", havingValue = "mock", matchIfMissing = true)
public class MockPaymentPort implements PaymentPort {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentPort.class);

    @Override
    public PaymentResult charge(PaymentRequest request) {
        log.warn(
                "Payment refused: no payment provider is configured tenantId={} customerReference={}",
                request.tenantId(), request.customerReference()
        );
        return PaymentResult.failure("No payment provider is configured for this tenant.");
    }
}
