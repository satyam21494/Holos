package com.bankvoiceagent.industry.utilities;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class UtilitiesModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.UTILITIES; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Outages
                "outage_report", "outage_status_by_address", "outage_restoration_estimate",
                "downed_line_hazard_report", "outage_alert_subscription", "intermittent_service_report",
                // Meter & usage
                "meter_reading_submission", "meter_reading_visit_request", "usage_inquiry",
                "usage_comparison", "meter_malfunction_report", "smart_meter_installation_request",
                "usage_spike_explanation",
                // Billing
                "billing_inquiry", "bill_payment", "bill_line_item_explanation", "bill_charge_dispute",
                "payment_plan_setup", "autopay_enrollment", "budget_billing_enrollment", "duplicate_bill_request",
                "disconnection_notice_inquiry", "assistance_program_application",
                // Service requests
                "service_start_move_in", "service_stop_move_out", "service_transfer", "connection_appointment_scheduling",
                "disconnection_appointment_scheduling", "service_line_inspection_request", "gas_leak_report",
                "water_leak_pressure_report", "technician_visit_request", "technician_appointment_check",
                "appointment_reschedule",
                // Account management
                "contact_address_update", "authorized_user_management", "payment_details_update",
                "account_closure_request", "final_bill_request", "deposit_refund_inquiry",
                // Field work / dispatch
                "dispatch_status_check", "priority_emergency_dispatch_request", "technician_arrival_confirmation",
                "technician_no_show_report",
                // Sustainability / programs
                "renewable_energy_program_enrollment", "solar_interconnection_inquiry",
                "energy_efficiency_rebate_inquiry", "energy_audit_request",
                // Safety & compliance
                "illegal_connection_theft_report", "safety_inspection_scheduling", "downed_pole_wiring_report",
                // Escalations
                "billing_dispute_escalation", "safety_critical_escalation", "formal_complaint_filing",
                "payment_link",
                "service_request",
                "human_handoff"
        );
    }
}
