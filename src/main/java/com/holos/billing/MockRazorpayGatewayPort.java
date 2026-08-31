package com.holos.billing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link RazorpayGatewayPort}: logs only, creates nothing real. No fake customer or
 * invoice id is invented — callers must handle a {@code null}/empty result, the same "don't
 * fabricate a provider identifier" discipline every mock adapter in this codebase already follows.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.billing", havingValue = "mock", matchIfMissing = true)
public class MockRazorpayGatewayPort implements RazorpayGatewayPort {

    private static final Logger log = LoggerFactory.getLogger(MockRazorpayGatewayPort.class);

    @Override
    public Optional<String> createCustomer(String name, String email, String contact) {
        log.info("Mock billing: no Razorpay customer created for name={} email={}", name, email);
        return Optional.empty();
    }

    @Override
    public RazorpayInvoiceResult createInvoice(
            String razorpayCustomerId, String description, long amountPaise, String currency, String notes
    ) {
        log.info(
                "Mock billing: no Razorpay invoice created amountPaise={} currency={} description={}",
                amountPaise, currency, description
        );
        return new RazorpayInvoiceResult(null, null);
    }

    @Override
    public RazorpayOrderResult createOrder(long amountPaise, String currency, String receipt) {
        log.info("Mock billing: no Razorpay order created amountPaise={} currency={} receipt={}",
                amountPaise, currency, receipt);
        return new RazorpayOrderResult(null, amountPaise, currency);
    }

    @Override
    public RazorpayRefundResult refundPayment(String razorpayPaymentId, long amountPaise, String notes) {
        log.info("Mock billing: no Razorpay refund created razorpayPaymentId={} amountPaise={}",
                razorpayPaymentId, amountPaise);
        return new RazorpayRefundResult(null, amountPaise, "mock");
    }

    @Override
    public List<RazorpayPaymentRecord> listPayments(Instant from, Instant to) {
        log.info("Mock billing: no real Razorpay payments to list between {} and {}", from, to);
        return List.of();
    }
}
