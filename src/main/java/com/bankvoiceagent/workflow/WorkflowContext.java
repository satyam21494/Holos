package com.bankvoiceagent.workflow;

import com.bankvoiceagent.domain.CustomerVerification;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything a workflow knows about the conversation so far.
 *
 * <p>Slots hold values already collected and redacted. The tenant is supplied by trusted context,
 * never by the caller, so a workflow cannot be pointed at another tenant's data by its own input.
 */
public final class WorkflowContext {

    private final String tenantId;
    private final String sessionId;
    private final String customerReference;
    private final CustomerVerification verification;
    private final boolean customerConfirmed;
    private final Map<String, String> slots;

    public WorkflowContext(
            String tenantId,
            String sessionId,
            String customerReference,
            CustomerVerification verification,
            boolean customerConfirmed,
            Map<String, String> slots
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.sessionId = sessionId;
        this.customerReference = customerReference;
        this.verification = verification == null ? CustomerVerification.ANONYMOUS : verification;
        this.customerConfirmed = customerConfirmed;
        this.slots = slots == null ? new LinkedHashMap<>() : new LinkedHashMap<>(slots);
    }

    public String tenantId() {
        return tenantId;
    }

    public String sessionId() {
        return sessionId;
    }

    public String customerReference() {
        return customerReference;
    }

    public CustomerVerification verification() {
        return verification;
    }

    public boolean customerConfirmed() {
        return customerConfirmed;
    }

    public Optional<String> slot(String name) {
        String value = slots.get(name);
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    public String requireSlot(String name) {
        return slot(name).orElseThrow(() ->
                new IllegalStateException("Workflow reached a phase without slot: " + name));
    }

    public Map<String, String> slots() {
        return Map.copyOf(slots);
    }

    public WorkflowContext withSlot(String name, String value) {
        Map<String, String> updated = new LinkedHashMap<>(slots);
        updated.put(name, value);
        return new WorkflowContext(tenantId, sessionId, customerReference, verification, customerConfirmed, updated);
    }

    public WorkflowContext confirmed() {
        return new WorkflowContext(tenantId, sessionId, customerReference, verification, true, slots);
    }
}
