package com.bankvoiceagent.industry.financial;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class FinancialServicesModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.FINANCIAL_SERVICES; }
    @Override public List<String> workflowKeys() {
        return List.of(
                "customer_authentication",
                // Account & balances
                "balance_inquiry", "available_balance_inquiry", "mini_statement", "full_statement_request",
                "pending_transaction_inquiry", "interest_earned_inquiry", "account_details_inquiry",
                "linked_accounts_summary", "multi_account_balance_summary", "foreign_currency_balance_inquiry",
                // Cards
                "card_block", "card_unblock", "card_fraud_report", "card_replacement_request", "card_activation",
                "card_pin_change", "card_limit_change", "card_international_usage_toggle", "card_channel_toggle",
                "card_delivery_status",
                // Loans & EMI
                "loan_emi_inquiry", "loan_next_emi_inquiry", "loan_emi_payment", "loan_foreclosure_inquiry",
                "loan_statement_request", "loan_interest_rate_inquiry", "loan_application_status",
                "loan_eligibility_inquiry", "loan_missed_payment_inquiry", "loan_restructuring_request",
                // Payments & transfers
                "fund_transfer_status", "failed_transaction_inquiry", "standing_instruction_setup",
                "standing_instruction_cancellation", "bill_pay", "cheque_book_request", "cheque_status_inquiry",
                "stop_cheque_payment",
                // Fraud, disputes & risk
                "fraud_report", "transaction_dispute", "account_freeze_request", "phishing_report",
                "chargeback_status_inquiry",
                // Servicing & branch
                "branch_locator", "branch_hours_inquiry", "branch_appointment_booking", "contact_details_update",
                "kyc_document_update", "nominee_update", "account_closure_request", "fd_rate_inquiry",
                "fd_booking_renewal", "locker_service_inquiry", "complaint_status_tracking",
                "human_handoff"
        );
    }
}
