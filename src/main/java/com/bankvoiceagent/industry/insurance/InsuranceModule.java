package com.bankvoiceagent.industry.insurance;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class InsuranceModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.INSURANCE; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Claims
                "claim_intake", "claim_status", "claim_document_submission", "claim_adjuster_contact_request",
                "claim_resolution_timeline_estimate", "claim_decision_dispute", "claim_reopen_request",
                "accident_incident_report",
                // Policy & coverage
                "policy_faq", "coverage_lookup", "proof_of_insurance_request", "policy_limits_deductible_inquiry",
                "rider_addition", "rider_removal", "beneficiary_update", "dependent_addition",
                "dependent_removal",
                // Premiums & billing
                "premium_amount_inquiry", "premium_payment", "autopay_setup", "payment_date_change",
                "installment_plan_setup", "grace_period_inquiry", "overpayment_refund_inquiry",
                // Renewal
                "renewal_date_inquiry", "policy_renewal", "renewal_premium_comparison", "auto_renewal_cancellation",
                "renewal_coverage_tier_change",
                // Policy changes
                "address_update", "vehicle_details_update", "vehicle_addition_removal", "driver_addition_removal",
                "coverage_amount_change", "home_details_update",
                // Quotes & new business
                "new_policy_quote_request", "bundle_discount_inquiry", "coverage_option_comparison",
                "quote_to_policy_conversion",
                // Cancellation
                "policy_cancellation", "cancellation_fee_refund_inquiry", "lapsed_policy_reinstatement",
                // Support & escalation
                "human_agent_request", "claim_handling_complaint", "denied_claim_escalation",
                "insurance_fraud_report",
                // Life/health specific
                "life_insurance_payout_inquiry", "health_network_provider_lookup",
                "procedure_preauthorization_status", "eob_walkthrough",
                // Miscellaneous
                "policy_declarations_document_request", "communication_preferences_update",
                "high_risk_identity_verification",
                "human_handoff"
        );
    }
}
