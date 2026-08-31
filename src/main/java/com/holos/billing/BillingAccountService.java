package com.holos.billing;

import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingAccountService {

    private final TenantBillingAccountRepository repository;
    private final RazorpayGatewayPort gateway;

    public BillingAccountService(TenantBillingAccountRepository repository, RazorpayGatewayPort gateway) {
        this.repository = repository;
        this.gateway = gateway;
    }

    /**
     * Create-or-update: a tenant has exactly one billing account. Creating one also asks the
     * configured gateway to create a real Razorpay customer (a no-op under the default mock
     * gateway) so a later invoice has something to bill against.
     */
    @Transactional
    public TenantBillingAccount ensureAccount(String tenantId, BillingPlan plan, String displayName, String ownerEmail) {
        Optional<TenantBillingAccount> existing = repository.findByTenantId(tenantId);
        if (existing.isPresent()) {
            TenantBillingAccount account = existing.get();
            account.changePlan(plan);
            return account;
        }

        String razorpayCustomerId = gateway.createCustomer(displayName, ownerEmail, null).orElse(null);
        TenantBillingAccount account = new TenantBillingAccount(tenantId, plan, razorpayCustomerId);
        account.startNewBillingPeriod(Instant.now());
        return repository.save(account);
    }

    @Transactional(readOnly = true)
    public Optional<TenantBillingAccount> find(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    /** Only {@link BillingDunningService} calls these -- see its own javadoc for the escalation/
     * recovery policy that decides when a tenant crosses into or out of this state. Both are
     * no-ops (not errors) when the tenant has no billing account yet, since a webhook can in
     * principle arrive for a tenant whose account row was never created. */
    @Transactional
    public void suspend(String tenantId) {
        repository.findByTenantId(tenantId).ifPresent(TenantBillingAccount::suspend);
    }

    @Transactional
    public void reactivate(String tenantId) {
        repository.findByTenantId(tenantId).ifPresent(TenantBillingAccount::reactivate);
    }
}
