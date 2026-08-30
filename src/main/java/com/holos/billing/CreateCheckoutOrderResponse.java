package com.holos.billing;

/** {@code keyId} is Razorpay's public {@code key_id} — safe to hand to the browser (it has no
 * power without {@code key_secret}, which never leaves the server) and returned here rather than
 * baked into a build-time frontend env var, since this codebase has no bundler doing that kind of
 * substitution for its static HTML/vanilla-JS pages the way Next.js/Vite/CRA would. */
public record CreateCheckoutOrderResponse(String orderId, long amountPaise, String currency, String keyId) {
}
