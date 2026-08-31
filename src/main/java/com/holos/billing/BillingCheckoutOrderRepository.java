package com.holos.billing;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingCheckoutOrderRepository extends JpaRepository<BillingCheckoutOrder, Long> {

    /** The idempotency check {@link BillingPlanUpgradeService#createOrder} runs before ever
     * calling Razorpay -- a hit here for a non-blank key means "return this exact order again,"
     * not "create a second one." */
    Optional<BillingCheckoutOrder> findByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);

    Optional<BillingCheckoutOrder> findByTenantIdAndRazorpayOrderId(String tenantId, String razorpayOrderId);
}
