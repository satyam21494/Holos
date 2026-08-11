package com.bankvoiceagent.industry.telecom;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TelecomModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.TELECOM; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Plans
                "plan_faq", "plan_upgrade", "plan_downgrade", "plan_comparison", "data_addon_purchase",
                "roaming_pack_activation", "family_shared_plan_management", "plan_renewal_reminder",
                // Billing
                "billing_inquiry", "bill_payment", "bill_line_item_explanation", "bill_charge_dispute",
                "autopay_setup", "duplicate_bill_request", "payment_plan_setup", "late_fee_waiver_request",
                // Outages & network
                "outage_status", "outage_status_by_location", "outage_restoration_estimate",
                "network_issue_report", "dropped_call_report", "coverage_check",
                // SIM & device
                "sim_activation", "sim_swap_replacement", "esim_provisioning", "device_unlock_request",
                "number_port_in_status", "number_port_out_request", "new_connection_activation",
                "device_upgrade_eligibility_check",
                // Technical support
                "technical_support", "router_reset_guidance", "wifi_troubleshooting", "internet_speed_complaint",
                "voicemail_setup_help", "apn_network_settings_guidance", "app_portal_login_issue",
                // Account management
                "contact_billing_address_update", "line_addition_removal", "line_suspension",
                "line_reactivation", "account_closure_request", "retention_offer_inquiry",
                // Value-added services
                "vas_subscription_management", "international_calling_rate_inquiry",
                "content_subscription_management", "parental_control_setup_inquiry",
                // Fraud & security
                "unauthorized_sim_swap_report", "suspicious_charges_report", "scam_call_pattern_report",
                "security_pin_reset",
                // Escalations
                "unresolved_technical_issue_escalation", "billing_dispute_escalation", "formal_complaint_filing",
                "human_handoff"
        );
    }
}
