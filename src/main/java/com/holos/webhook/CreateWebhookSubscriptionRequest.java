package com.holos.webhook;

/** {@code eventTypes} is a comma-separated list of outbox event type names (e.g.
 * {@code "CallCompleted,CardBlocked"}); omitted or blank subscribes to every event type. */
public record CreateWebhookSubscriptionRequest(String targetUrl, String eventTypes) {
}
