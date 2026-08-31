package com.holos.billing;

import java.util.Optional;

/**
 * The one external dependency {@link BillingAccountService}/{@link BillingInvoiceService} have:
 * Razorpay's Customers and Invoices APIs. Split out from persistence the same way
 * {@code CrmSyncPort} is split from {@code CrmConnectionService} — this port only ever talks to
 * Razorpay, never touches a repository.
 */
public interface RazorpayGatewayPort {

    /** Empty under the mock gateway: no real customer exists to reference. */
    Optional<String> createCustomer(String name, String email, String contact);

    RazorpayInvoiceResult createInvoice(
            String razorpayCustomerId, String description, long amountPaise, String currency, String notes
    );

    /** Standard Checkout's order-creation primitive — see {@link CheckoutService}. Distinct from
     * {@link #createInvoice}: no customer id, no hosted invoice page, just the order a browser
     * checkout modal opens against. */
    RazorpayOrderResult createOrder(long amountPaise, String currency, String receipt);

    /** Refunds a real captured payment — see {@link BillingRefundService}. {@code amountPaise}
     * less than the original payment is a genuine partial refund, Razorpay's own supported case;
     * this port does not enforce that constraint itself, since only Razorpay's own API knows the
     * original payment's actual captured amount to validate against. */
    RazorpayRefundResult refundPayment(String razorpayPaymentId, long amountPaise, String notes);
}
