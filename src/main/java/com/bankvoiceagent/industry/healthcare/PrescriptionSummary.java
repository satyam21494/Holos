package com.bankvoiceagent.industry.healthcare;

/**
 * A prescription, shaped on FHIR {@code MedicationRequest}.
 *
 * <p>Carries no diagnosis, condition, dosage instruction, or clinical note. A voice agent moving a
 * refill request has no use for them, and anything it holds can end up in a transcript.
 *
 * @param status                   FHIR MedicationRequest.status
 * @param refillsRemaining         repeats left before renewal is needed
 * @param requiresPrescriberReview prescriber must authorise before dispensing
 * @param controlledSubstance      never refilled by an automated agent
 */
public record PrescriptionSummary(
        String prescriptionId,
        String medicationName,
        PrescriptionStatus status,
        int refillsRemaining,
        boolean requiresPrescriberReview,
        boolean controlledSubstance
) {
}
