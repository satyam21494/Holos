package com.holos.billing;

import com.holos.voice.TelephonySignatureValidator;
import org.springframework.stereotype.Service;

/**
 * Razorpay Standard Checkout — the browser-modal, customer-present flow (create an order, open
 * {@code checkout.js} against it, verify the signature the modal hands back on success). Distinct
 * from the rest of this package's Razorpay usage: {@link BillingInvoiceService} generates a
 * hosted-invoice-page payment for a tenant's subscription; this is a standalone, one-off payment
 * collection primitive with no invoice or customer behind it. Reuses the same {@link
 * RazorpayGatewayPort} mock/real gating (`agent.provider.billing`) as the rest of the package
 * rather than inventing a separate on/off switch for what's still the same underlying account.
 */
@Service
public class CheckoutService {

    private final RazorpayGatewayPort gateway;
    private final RazorpayProperties properties;
    private final TelephonySignatureValidator signatureValidator;

    public CheckoutService(
            RazorpayGatewayPort gateway, RazorpayProperties properties, TelephonySignatureValidator signatureValidator
    ) {
        this.gateway = gateway;
        this.properties = properties;
        this.signatureValidator = signatureValidator;
    }

    public CreateCheckoutOrderResponse createOrder(CreateCheckoutOrderRequest request) {
        String currency = (request.currency() == null || request.currency().isBlank()) ? "INR" : request.currency();
        RazorpayOrderResult order = gateway.createOrder(request.amountPaise(), currency, request.receipt());
        if (order.orderId() == null) {
            // The mock gateway's documented behavior (agent.provider.billing != "razorpay"): no
            // real order exists for the frontend to open a checkout modal against. Surfacing this
            // as a clear failure here is better than handing the browser a null order_id and
            // letting checkout.js fail in a much more confusing way client-side.
            throw new CheckoutProviderNotConfiguredException();
        }
        return new CreateCheckoutOrderResponse(order.orderId(), order.amountPaise(), order.currency(), properties.getKeyId());
    }

    public VerifyCheckoutPaymentResponse verifyPayment(VerifyCheckoutPaymentRequest request) {
        boolean verified = signatureValidator.isValidRazorpayPaymentSignature(
                request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature(), properties.getKeySecret());
        return new VerifyCheckoutPaymentResponse(verified);
    }
}
