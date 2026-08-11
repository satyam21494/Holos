package com.bankvoiceagent.industry.hotels;

import com.bankvoiceagent.industry.IndustryModule;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HotelsModule implements IndustryModule {
    @Override public IndustryType type() { return IndustryType.HOTELS; }
    @Override public List<String> workflowKeys() {
        return List.of(
                // Reservations
                "reservation_book", "reservation_modify", "reservation_cancel", "reservation_status_check",
                "room_upgrade_request", "add_guest_to_reservation", "group_block_booking_inquiry",
                "corporate_rate_booking",
                // Pre-arrival
                "early_check_in_request", "late_checkout_request", "special_request_note",
                "airport_transfer_booking", "arrival_time_confirmation",
                // In-stay guest services
                "housekeeping_request", "room_service_order", "wake_up_call_scheduling",
                "extra_amenities_request", "maintenance_issue_report", "room_change_request",
                "do_not_disturb_toggle", "in_hotel_restaurant_reservation", "spa_gym_booking",
                "concierge_recommendation_request", "local_transportation_booking",
                // Amenities & facility info
                "pool_gym_hours_inquiry", "wifi_access_help", "parking_info_inquiry", "pet_policy_inquiry",
                "business_center_availability",
                // Billing & folio
                "folio_balance_inquiry", "folio_charge_dispute", "split_billing_request", "invoice_request",
                "incidentals_payment_change",
                // Loyalty
                "loyalty_points_balance_inquiry", "loyalty_points_redemption", "loyalty_tier_status_inquiry",
                "loyalty_enrollment",
                // Post-stay
                "lost_item_report", "stay_review_feedback", "post_stay_charge_dispute", "duplicate_receipt_request",
                // Group/event
                "event_space_inquiry", "wedding_block_booking_inquiry", "conference_room_booking",
                // Cancellation/policy
                "cancellation_policy_inquiry", "refund_status_inquiry", "no_show_fee_dispute",
                "flexible_date_insurance_inquiry",
                // Escalations
                "duty_manager_complaint_escalation", "emergency_assistance_request",
                "accessibility_accommodation_request",
                "guest_services",
                "human_handoff"
        );
    }
}
