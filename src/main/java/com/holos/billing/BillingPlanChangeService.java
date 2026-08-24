package com.holos.billing;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingPlanChangeService {

    private final BillingAccountService accountService;
    private final BillingPlanChangeRepository repository;

    public BillingPlanChangeService(BillingAccountService accountService, BillingPlanChangeRepository repository) {
        this.accountService = accountService;
        this.repository = repository;
    }

    @Transactional
    public TenantBillingAccount changePlan(
            String tenantId, BillingPlan plan, String reason, String displayName, String ownerEmail
    ) {
        BillingPlan before = accountService.find(tenantId).map(TenantBillingAccount::getPlan).orElse(null);
        TenantBillingAccount account = accountService.ensureAccount(tenantId, plan, displayName, ownerEmail);
        if (before != plan) {
            repository.save(new BillingPlanChange(tenantId, before, plan, reason));
        }
        return account;
    }

    @Transactional(readOnly = true)
    public List<BillingPlanChange> list(String tenantId) {
        return repository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }
}
