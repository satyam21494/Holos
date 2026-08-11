package com.bankvoiceagent.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TranscriptRedactorTest {

    private final TranscriptRedactor redactor = new TranscriptRedactor();

    @Test
    void redactsCardsLongNumbersAndEmails() {
        String result = redactor.redact("My card is 4111 1111 1111 1111 and email is alex@example.com id 987654321. OTP is 654321 and cvv 123.");

        assertThat(result)
                .contains("[REDACTED_CARD]")
                .contains("[REDACTED_EMAIL]")
                .contains("[REDACTED_NUMBER]")
                .contains("[REDACTED_SECRET]")
                .doesNotContain("4111")
                .doesNotContain("alex@example.com")
                .doesNotContain("654321")
                .doesNotContain("cvv 123");
    }
}
