package com.bankvoiceagent.industry.healthcare.workflow;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.healthcare.PharmacyClient;
import com.bankvoiceagent.industry.healthcare.PrescriptionSummary;
import com.bankvoiceagent.tools.ToolAuthLevel;
import com.bankvoiceagent.workflow.LifecycleWorkflow;
import com.bankvoiceagent.workflow.WorkflowContext;
import com.bankvoiceagent.workflow.WorkflowPhase;
import com.bankvoiceagent.workflow.WorkflowResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Requests a refill on an existing prescription.
 *
 * <p>Three refusals are deliberate and must not be relaxed for convenience:
 *
 * <ul>
 *   <li><b>Controlled substances are never refilled automatically.</b> They carry diversion and
 *       overdose risk and are regulated; a voice agent is the wrong place to authorise one.</li>
 *   <li><b>A prescription needing prescriber review goes to a person</b>, because the review is a
 *       clinical judgement the agent cannot make.</li>
 *   <li><b>No refills remaining goes to a person</b> rather than being refused flatly — the patient
 *       still needs their medication, and the answer is a renewal, not a dead end.</li>
 * </ul>
 *
 * <p>The workflow never states a diagnosis, dosage advice, or anything else clinical. It moves a
 * request; it does not give medical guidance.
 */
@Component
public class PrescriptionRefillWorkflow implements LifecycleWorkflow {

    static final String SLOT_MEDICATION = "medication_name";

    private final PharmacyClient pharmacyClient;

    public PrescriptionRefillWorkflow(PharmacyClient pharmacyClient) {
        this.pharmacyClient = pharmacyClient;
    }

    @Override
    public String workflowKey() {
        return "prescription_refill_request";
    }

    @Override
    public IndustryType industry() {
        return IndustryType.HEALTHCARE;
    }

    @Override
    public List<String> requiredSlots() {
        return List.of(SLOT_MEDICATION);
    }

    @Override
    public ToolAuthLevel requiredAuthLevel() {
        // Prescription data is health information: nothing less than a verified patient.
        return ToolAuthLevel.VERIFIED;
    }

    @Override
    public boolean requiresConfirmation() {
        return true;
    }

    @Override
    public Optional<WorkflowResult> lookup(WorkflowContext context) {
        Optional<PrescriptionSummary> prescription = prescription(context);
        if (prescription.isEmpty()) {
            return Optional.of(WorkflowResult.handedOff(
                    "I could not find that prescription on your record. "
                            + "Let me put you through to the pharmacy team.",
                    WorkflowPhase.LOOKUP));
        }

        PrescriptionSummary summary = prescription.get();

        if (!summary.status().refillable()) {
            return Optional.of(WorkflowResult.handedOff(
                    "That prescription is not currently active, so it needs a clinician to look at it. "
                            + "I am connecting you with the team who can help.",
                    WorkflowPhase.LOOKUP));
        }
        if (summary.controlledSubstance()) {
            return Optional.of(WorkflowResult.handedOff(
                    "That medication has to be handled by the pharmacy team directly. "
                            + "I am connecting you now.",
                    WorkflowPhase.LOOKUP));
        }
        if (summary.requiresPrescriberReview()) {
            return Optional.of(WorkflowResult.handedOff(
                    "That prescription needs your prescriber to review it before it can be refilled. "
                            + "I am connecting you with the team who can arrange that.",
                    WorkflowPhase.LOOKUP));
        }
        if (summary.refillsRemaining() <= 0) {
            return Optional.of(WorkflowResult.handedOff(
                    "There are no refills left on that prescription, so it needs renewing. "
                            + "I am connecting you with the team who can help.",
                    WorkflowPhase.LOOKUP));
        }
        return Optional.empty();
    }

    @Override
    public String confirmationPrompt(WorkflowContext context) {
        return "Just to confirm: you would like a refill of "
                + context.requireSlot(SLOT_MEDICATION) + ". Shall I request it?";
    }

    @Override
    public WorkflowResult act(WorkflowContext context) {
        PrescriptionSummary summary = prescription(context).orElseThrow();
        String reference = pharmacyClient.requestRefill(context.tenantId(), summary.prescriptionId());
        return WorkflowResult.completed(
                "I have requested your refill. Your reference is " + reference
                        + ". The pharmacy will confirm when it is ready.",
                reference,
                Map.of("refillsRemaining", String.valueOf(summary.refillsRemaining()))
        );
    }

    @Override
    public String promptForSlot(String slotName) {
        return "Which medication would you like refilled?";
    }

    private Optional<PrescriptionSummary> prescription(WorkflowContext context) {
        return pharmacyClient.findPrescription(
                context.tenantId(),
                context.customerReference(),
                context.slot(SLOT_MEDICATION).orElse(null));
    }
}
