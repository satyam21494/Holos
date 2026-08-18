package com.holos.webhook;

import java.time.Instant;
import java.util.List;

/** {@code secret} is populated only by {@link #withSecret}, used exactly once — the response to
 * the {@code POST} that created this subscription. Every other read ({@code #from}) omits it: the
 * signing secret is shown once, at creation, the same "shown once, never again" discipline any real
 * webhook provider (Stripe, GitHub) already applies to its own signing secrets — this codebase
 * never persists it anywhere a later read could leak it back out. */
public record WebhookSubscriptionResponse(
        Long id,
        String targetUrl,
        List<String> eventTypes,
        boolean enabled,
        Instant createdAt,
        String secret
) {

    public static WebhookSubscriptionResponse from(WebhookSubscription subscription) {
        return new WebhookSubscriptionResponse(
                subscription.getId(),
                subscription.getTargetUrl(),
                subscription.eventTypeList(),
                subscription.isEnabled(),
                subscription.getCreatedAt(),
                null
        );
    }

    public static WebhookSubscriptionResponse withSecret(WebhookSubscription subscription) {
        return new WebhookSubscriptionResponse(
                subscription.getId(),
                subscription.getTargetUrl(),
                subscription.eventTypeList(),
                subscription.isEnabled(),
                subscription.getCreatedAt(),
                subscription.getSecret()
        );
    }
}
