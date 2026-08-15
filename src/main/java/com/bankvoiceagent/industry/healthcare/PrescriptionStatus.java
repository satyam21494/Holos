package com.bankvoiceagent.industry.healthcare;

/**
 * Prescription state, using the HL7 FHIR {@code MedicationRequest.status} vocabulary rather than an
 * invented one, so an adapter over a real EHR maps values across directly instead of guessing.
 *
 * @see <a href="http://hl7.org/fhir/R4/medicationrequest.html">FHIR R4 MedicationRequest</a>
 */
public enum PrescriptionStatus {
    ACTIVE,
    ON_HOLD,
    CANCELLED,
    COMPLETED,
    ENTERED_IN_ERROR,
    STOPPED,
    DRAFT,
    UNKNOWN;

    /** Only an active prescription can be refilled without clinical involvement. */
    public boolean refillable() {
        return this == ACTIVE;
    }
}
