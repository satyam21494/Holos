package com.bankvoiceagent.industry.healthcare;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default pharmacy adapter. Fabricates prescriptions deterministically from the medication name so
 * tests can exercise each branch: names containing "control" are controlled substances, names
 * containing "review" need prescriber authorisation, "expired" has no refills left, and "stopped" is no
 * longer active.
 */
@Component
@ConditionalOnProperty(name = "agent.healthcare.pharmacy-provider", havingValue = "mock", matchIfMissing = true)
public class MockPharmacyClient implements PharmacyClient {

    private final Map<String, String> refills = new ConcurrentHashMap<>();

    @Override
    public Optional<PrescriptionSummary> findPrescription(
            String tenantId,
            String customerReference,
            String medicationName
    ) {
        if (medicationName == null || medicationName.isBlank()) {
            return Optional.empty();
        }
        String normalized = medicationName.toLowerCase(Locale.ROOT);
        if (normalized.contains("unknown")) {
            return Optional.empty();
        }
        return Optional.of(new PrescriptionSummary(
                "rx_" + Math.abs(normalized.hashCode()),
                medicationName.trim(),
                normalized.contains("stopped") ? PrescriptionStatus.STOPPED : PrescriptionStatus.ACTIVE,
                normalized.contains("expired") ? 0 : 2,
                normalized.contains("review"),
                normalized.contains("control")
        ));
    }

    @Override
    public String requestRefill(String tenantId, String prescriptionId) {
        String reference = "rfl_" + UUID.randomUUID();
        refills.put(prescriptionId, reference);
        return reference;
    }

    @Override
    public String providerName() {
        return "mock";
    }
}
