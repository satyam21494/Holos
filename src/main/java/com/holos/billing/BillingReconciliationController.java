package com.holos.billing;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/**
 * Platform-level, not tenant-scoped ({@code /api/v1/admin/...}, the same pattern {@code
 * ComplianceController} already uses) -- Razorpay is one account shared across every tenant, so
 * "reconcile Holos against Razorpay's own records" is inherently a platform-wide question, not a
 * per-tenant one. See {@link BillingReconciliationService}.
 */
@RestController
public class BillingReconciliationController {

    private final BillingReconciliationService reconciliationService;

    public BillingReconciliationController(BillingReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    /** {@code lookbackDays} defaults to 7 and is capped at 90 -- a reconciliation run's cost is
     * real (a real, paginated call against Razorpay's Payments API per invocation), and this is a
     * dashboard an operator triggers on demand, not something that should be able to accidentally
     * request years of history in one call. */
    @GetMapping("/api/v1/admin/billing/reconciliation")
    @PreAuthorize("hasRole('ADMIN')")
    public BillingReconciliationReport reconciliation(
            @RequestParam(name = "lookbackDays", defaultValue = "7") int lookbackDays
    ) {
        if (lookbackDays < 1 || lookbackDays > 90) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "lookbackDays must be between 1 and 90");
        }
        Instant to = Instant.now();
        Instant from = to.minus(lookbackDays, ChronoUnit.DAYS);
        return reconciliationService.reconcile(from, to);
    }
}
