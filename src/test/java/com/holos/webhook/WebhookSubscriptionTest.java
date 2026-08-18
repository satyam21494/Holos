package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WebhookSubscriptionTest {

    @Test
    void aNullEventTypeFilterMatchesEverything() {
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", null, "secret");

        assertThat(subscription.matches("CallCompleted")).isTrue();
        assertThat(subscription.matches("AnythingAtAll")).isTrue();
    }

    @Test
    void aBlankEventTypeFilterMatchesEverything() {
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", "  ", "secret");

        assertThat(subscription.matches("CallCompleted")).isTrue();
    }

    @Test
    void aCommaSeparatedFilterOnlyMatchesListedTypes() {
        WebhookSubscription subscription = new WebhookSubscription(
                "acme-bank", "https://example.com/hook", "CallCompleted, CardBlocked", "secret");

        assertThat(subscription.matches("CallCompleted")).isTrue();
        assertThat(subscription.matches("CardBlocked")).isTrue();
        assertThat(subscription.matches("BillPaid")).isFalse();
    }

    @Test
    void eventTypeListReturnsTheParsedTypesTrimmed() {
        WebhookSubscription subscription = new WebhookSubscription(
                "acme-bank", "https://example.com/hook", "CallCompleted, CardBlocked", "secret");

        assertThat(subscription.eventTypeList()).containsExactlyInAnyOrder("CallCompleted", "CardBlocked");
    }

    @Test
    void eventTypeListIsEmptyWhenTheFilterIsNull() {
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", null, "secret");

        assertThat(subscription.eventTypeList()).isEmpty();
    }
}
