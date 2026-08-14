package com.bankvoiceagent.integration;

/**
 * The minimum a voice agent needs about a caller. Deliberately excludes payment instruments,
 * government identifiers, and health data.
 *
 * @param customerReference opaque tenant-side customer id
 * @param displayName       name to greet the caller by
 * @param preferredLanguage BCP-47 tag, or null
 * @param maskedContact     masked phone or email for confirmation only
 */
public record CrmContact(
        String customerReference,
        String displayName,
        String preferredLanguage,
        String maskedContact
) {
}
