package com.bankvoiceagent.integration;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default CRM adapter: keeps interactions in memory so the platform runs without a vendor
 * integration. Contacts are keyed by tenant so the fake cannot leak across tenants either.
 */
@Component
@ConditionalOnProperty(name = "agent.integration.crm.provider", havingValue = "memory", matchIfMissing = true)
public class InMemoryCrmAdapter implements CrmPort {

    private final Map<String, CrmContact> contacts = new ConcurrentHashMap<>();
    private final Map<String, CrmInteraction> interactions = new ConcurrentHashMap<>();

    @Override
    public Optional<CrmContact> findByCustomerReference(String tenantId, String customerReference) {
        return Optional.ofNullable(contacts.get(key(tenantId, customerReference)));
    }

    @Override
    public String recordInteraction(CrmInteraction interaction) {
        String id = "crm_" + UUID.randomUUID();
        interactions.put(id, interaction);
        return id;
    }

    @Override
    public String providerName() {
        return "memory";
    }

    /** Test and demo seam for preloading a contact. */
    public void seed(String tenantId, CrmContact contact) {
        contacts.put(key(tenantId, contact.customerReference()), contact);
    }

    public Optional<CrmInteraction> interaction(String interactionId) {
        return Optional.ofNullable(interactions.get(interactionId));
    }

    private String key(String tenantId, String customerReference) {
        return tenantId + "|" + customerReference;
    }
}
