package com.bankvoiceagent.industry.healthcare;

import java.util.Optional;

/**
 * Pharmacy / prescription system boundary.
 *
 * <p>Returns only what a refill conversation needs: whether a prescription exists, whether refills
 * remain, and whether it needs a prescriber's review. Deliberately exposes no diagnosis, condition,
 * or clinical note — a voice agent has no business reading those aloud, and they would otherwise
 * end up in transcripts.
 */
public interface PharmacyClient {

    Optional<PrescriptionSummary> findPrescription(String tenantId, String customerReference, String medicationName);

    /** Requests a refill; returns the pharmacy's reference. */
    String requestRefill(String tenantId, String prescriptionId);

    String providerName();
}
