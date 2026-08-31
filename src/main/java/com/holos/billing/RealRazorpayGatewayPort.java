package com.holos.billing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Disabled by default, like every other real provider adapter in this codebase. */
@Component
@ConditionalOnProperty(name = "agent.provider.billing", havingValue = "razorpay")
public class RealRazorpayGatewayPort implements RazorpayGatewayPort {

    private final RazorpayClient client;

    public RealRazorpayGatewayPort(RazorpayClient client) {
        this.client = client;
    }

    @Override
    public Optional<String> createCustomer(String name, String email, String contact) {
        return Optional.of(client.createCustomer(name, email, contact));
    }

    @Override
    public RazorpayInvoiceResult createInvoice(
            String razorpayCustomerId, String description, long amountPaise, String currency, String notes
    ) {
        return client.createInvoice(razorpayCustomerId, description, amountPaise, currency, notes);
    }

    @Override
    public RazorpayOrderResult createOrder(long amountPaise, String currency, String receipt) {
        return client.createOrder(amountPaise, currency, receipt);
    }

    @Override
    public RazorpayRefundResult refundPayment(String razorpayPaymentId, long amountPaise, String notes) {
        return client.refundPayment(razorpayPaymentId, amountPaise, notes);
    }

    @Override
    public List<RazorpayPaymentRecord> listPayments(Instant from, Instant to) {
        return client.listPayments(from, to);
    }
}
