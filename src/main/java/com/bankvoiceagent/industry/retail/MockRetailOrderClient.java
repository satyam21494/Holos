package com.bankvoiceagent.industry.retail;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default retail adapter. Order references drive the branch under test: "delivered" is fulfilled,
 * "unpaid" is pending payment, "old" is outside the return window, "unknown" does not exist.
 */
@Component
@ConditionalOnProperty(name = "agent.retail.provider", havingValue = "mock", matchIfMissing = true)
public class MockRetailOrderClient implements RetailOrderClient {

    @Override
    public Optional<RetailOrder> findOrder(String tenantId, String customerReference, String orderReference) {
        if (orderReference == null || orderReference.isBlank()) {
            return Optional.empty();
        }
        String normalized = orderReference.toLowerCase(Locale.ROOT);
        if (normalized.contains("unknown")) {
            return Optional.empty();
        }
        boolean delivered = normalized.contains("delivered");
        boolean unpaid = normalized.contains("unpaid");
        boolean old = normalized.contains("old");
        return Optional.of(new RetailOrder(
                orderReference,
                unpaid ? FinancialStatus.PENDING : FinancialStatus.PAID,
                delivered ? FulfillmentStatus.FULFILLED : FulfillmentStatus.IN_PROGRESS,
                LocalDate.now().minusDays(old ? 90 : 4),
                LocalDate.now().plusDays(delivered ? 0 : 3),
                delivered ? "trk_" + Math.abs(normalized.hashCode()) : null,
                !old
        ));
    }

    @Override
    public String requestReturn(String tenantId, String orderReference, String reason) {
        return "ret_" + UUID.randomUUID();
    }

    @Override
    public String providerName() {
        return "mock";
    }
}
