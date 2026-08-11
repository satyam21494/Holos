package com.bankvoiceagent.industry.healthcare;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HealthcareModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.HEALTHCARE; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Appointments
                "appointment_book", "appointment_reschedule", "appointment_cancel", "urgent_appointment_request",
                "next_available_slot_check", "follow_up_appointment_book", "telehealth_visit_book",
                "appointment_confirmation_callback",
                // Provider & network
                "provider_search_by_specialty", "provider_network_check", "provider_clinic_info",
                "second_opinion_referral", "provider_availability_check",
                // Prescriptions
                "prescription_refill_request", "prescription_refill_status", "prescription_delivery_inquiry",
                "prescription_issue_report", "prior_authorization_status",
                // Billing & insurance
                "bill_balance_inquiry", "bill_payment", "bill_payment_plan_setup", "insurance_coverage_inquiry",
                "eob_explanation", "insurance_card_update", "claim_status_inquiry", "billing_dispute",
                // Intake & pre-visit
                "pre_visit_symptom_intake", "pre_visit_insurance_verification", "demographic_info_update",
                "emergency_contact_update", "consent_form_reminder",
                // Test results & records
                "lab_results_status", "medical_records_request", "medical_records_transfer",
                "results_availability_inquiry",
                // Care navigation
                "care_navigation", "urgent_care_er_locator", "post_discharge_followup_scheduling",
                "chronic_condition_checkin", "medication_adherence_reminder",
                // Escalations
                "urgent_symptom_escalation", "on_call_physician_escalation", "emergency_redirect",
                // Administrative
                "primary_care_physician_update", "interpreter_accommodation_request",
                "accessibility_accommodation_request", "clinic_transfer_request", "visitor_policy_inquiry",
                "vaccine_appointment_booking", "clinic_faq", "patient_complaint_filing",
                "caller_identity_verification",
                "human_handoff"
        );
    }
}
