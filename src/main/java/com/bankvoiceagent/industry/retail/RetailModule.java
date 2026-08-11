package com.bankvoiceagent.industry.retail;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RetailModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.RETAIL; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Orders
                "order_status", "shipment_tracking", "order_modify", "order_cancel", "reorder_past_purchase",
                "phone_order_placement", "delivery_date_estimate", "shipment_combine_split_inquiry",
                // Returns & exchanges
                "return_request", "exchange_request", "return_status_check", "return_label_request",
                "refund_status_check", "refund_amount_dispute", "extended_return_window_inquiry",
                // Product support
                "product_faq", "product_availability_online", "product_availability_in_store",
                "product_specification_inquiry", "product_comparison", "compatibility_sizing_inquiry",
                "warranty_coverage_inquiry", "warranty_claim_filing", "defective_product_report",
                "replacement_parts_request",
                // Payments & billing
                "payment_status_check", "payment_method_update", "charge_dispute", "gift_card_balance_inquiry",
                "store_credit_application", "installment_bnpl_inquiry",
                // Delivery & fulfillment
                "delivery_reschedule", "delivery_address_change", "missing_package_report",
                "damaged_item_report", "pickup_status_check", "delivery_instructions_update",
                // Account & loyalty
                "loyalty_points_balance_inquiry", "loyalty_points_redemption", "account_contact_update",
                "password_reset_request", "membership_tier_inquiry", "auto_replenish_management",
                // Store info
                "store_hours_inquiry", "store_location_inquiry", "in_store_stock_check",
                "in_store_event_promotion_inquiry",
                // Promotions
                "promo_code_application", "current_sale_inquiry", "price_match_inquiry", "restock_inquiry",
                // Escalations
                "order_issue_escalation", "product_service_complaint", "account_fraud_report",
                "delivery_issue",
                "human_handoff"
        );
    }
}
