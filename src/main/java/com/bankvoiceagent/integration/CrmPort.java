package com.bankvoiceagent.integration;

import java.util.Optional;

/**
 * Customer relationship system boundary.
 *
 * <p>Reads are deliberately narrow: the runtime needs enough to greet a caller and attach an
 * interaction, not a full customer record. Implementations must not return payment instruments,
 * government identifiers, or health data — a voice agent has no use for them and they would end up
 * in prompts and transcripts.
 */
public interface CrmPort {

    Optional<CrmContact> findByCustomerReference(String tenantId, String customerReference);

    /** Records that a conversation happened. Returns the provider's interaction id. */
    String recordInteraction(CrmInteraction interaction);

    String providerName();
}
