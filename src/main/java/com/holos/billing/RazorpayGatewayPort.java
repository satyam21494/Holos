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
}
