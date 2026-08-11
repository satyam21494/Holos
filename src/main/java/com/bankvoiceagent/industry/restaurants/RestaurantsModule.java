package com.bankvoiceagent.industry.restaurants;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RestaurantsModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.RESTAURANTS; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Reservations
                "reservation_book", "reservation_modify", "reservation_cancel", "waitlist_join",
                "wait_time_check", "large_party_booking", "special_occasion_note",
                // Ordering
                "order_pickup_place", "order_delivery_place", "order_modify", "order_cancel", "order_repeat",
                "menu_faq", "allergen_info_inquiry", "order_customization", "promo_code_application",
                "scheduled_pickup_order",
                // Delivery
                "delivery_order_status", "delivery_eta_inquiry", "late_delivery_report",
                "missing_wrong_item_report", "redelivery_request", "delivery_address_change",
                // Catering & events
                "catering_quote_request", "catering_order_booking", "event_menu_customization_inquiry",
                "corporate_bulk_order_booking",
                // Payments
                "bill_payment", "split_bill_inquiry", "charge_dispute", "receipt_request",
                "order_issue_refund_request",
                // Guest care
                "food_quality_complaint", "service_complaint", "billing_error_report", "manager_callback_request",
                "general_feedback_rating",
                // Loyalty & marketing
                "loyalty_points_balance_inquiry", "loyalty_reward_redemption", "promotion_inquiry",
                "loyalty_program_signup", "marketing_opt_out",
                // Hours & location
                "restaurant_hours_inquiry", "location_directions_inquiry", "parking_availability_inquiry",
                "location_open_now_check", "multi_location_availability_check",
                // Dietary/accessibility
                "dietary_menu_inquiry", "accessible_seating_request", "kids_menu_inquiry",
                // Escalations
                "food_safety_escalation",
                "order_status",
                "delivery_issue",
                "human_handoff"
        );
    }
}
