package com.bankvoiceagent.industry.consumer;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ConsumerServicesModule implements IndustryModule {

    @Override
    public IndustryType type() {
        return IndustryType.CONSUMER_SERVICES;
    }

    @Override
    public List<String> workflowKeys() {
        return List.of(
                "faq",
                // Booking & scheduling
                "appointment_book", "appointment_reschedule", "appointment_cancel", "emergency_service_request",
                "recurring_service_setup", "technician_availability_check", "specific_technician_request",
                "appointment_confirmation_callback",
                // Dispatch & job tracking
                "technician_eta", "technician_location_tracking", "service_status", "technician_delay_notice",
                "job_reassignment_request", "job_completion_confirmation", "job_photo_request",
                // Payments
                "payment_link", "itemized_invoice_request", "charge_dispute", "promo_code_application",
                "installment_plan_setup", "cancellation_refund_request",
                // Quotes & estimates
                "quote_request", "quote_comparison", "quote_approval", "quote_follow_up",
                // Service history & records
                "service_history_lookup", "warranty_details_request", "warranty_claim_filing",
                "maintenance_reminder_setup",
                // Customer support
                "service_inquiry", "service_area_coverage_check", "missed_call_callback_request",
                "service_quality_complaint", "manager_callback_request",
                // Account management
                "contact_address_update", "preferred_contact_method_update", "subscription_cancellation",
                "recurring_service_pause", "property_add_remove",
                // Emergency/urgent
                "emergency_report", "priority_dispatch_request", "emergency_surcharge_inquiry",
                // Feedback
                "service_rating", "technician_feedback", "re_service_request",
                // Marketing/retention
                "promotion_inquiry", "referral_program_inquiry", "loyalty_points_balance_inquiry",
                "marketing_opt_out", "annual_contract_renewal", "new_service_offering_inquiry",
                "human_handoff"
        );
    }
}
