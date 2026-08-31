package com.holos.billing;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Razorpay Standard Checkout. Deliberately unauthenticated ({@code SecurityConfig} permits both
 * routes) the same way {@code /api/v1/signup} is — a checkout button is, by its nature, something
 * a not-yet-authenticated visitor clicks, the same reasoning that endpoint's own comment gives.
 *
 * <p>Stateless on purpose: nothing here writes a database row. The task this controller answers is
 * "create an order, verify the signature the modal hands back" — not "record a payment against a
 * tenant's account." Wiring a verified payment into a real business record ({@code BillingInvoice},
 * a new order/payment table, or something else entirely) depends on what that payment is actually
 * for, which this generic checkout entry point has no way to know; that's real, separate follow-up
 * work for whoever calls this with a specific use case in mind, not attempted here.
 */
@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {

    private static final Logger log = LoggerFactory.getLogger(CheckoutController.class);

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/orders")
    public CreateCheckoutOrderResponse createOrder(@Valid @RequestBody CreateCheckoutOrderRequest request) {
        try {
            return checkoutService.createOrder(request);
        } catch (CheckoutProviderNotConfiguredException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        } catch (RazorpayApiException ex) {
            log.warn("Razorpay order creation failed: {}", ex.getMessage());
            // 503 is this codebase's own synthesized code for "Razorpay is unavailable right now"
            // (a network failure, or RazorpayCircuitBreaker short-circuiting after repeated
            // failures) -- surfaced as SERVICE_UNAVAILABLE so a caller knows to retry later,
            // distinct from a real 401/other error Razorpay itself returned.
            HttpStatus status = switch (ex.getStatusCode()) {
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 503 -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.INTERNAL_SERVER_ERROR;
            };
            throw new ResponseStatusException(status, ex.getMessage());
        }
    }

    @PostMapping("/orders/verify")
    public ResponseEntity<VerifyCheckoutPaymentResponse> verifyPayment(@Valid @RequestBody VerifyCheckoutPaymentRequest request) {
        VerifyCheckoutPaymentResponse response = checkoutService.verifyPayment(request);
        // "Signature mismatch: return 400, do NOT mark as paid" -- a mismatch is a real client
        // error (the caller doesn't hold a payment this endpoint can vouch for), not a 200 with a
        // false flag buried in the body.
        return response.verified() ? ResponseEntity.ok(response) : ResponseEntity.badRequest().body(response);
    }
}
