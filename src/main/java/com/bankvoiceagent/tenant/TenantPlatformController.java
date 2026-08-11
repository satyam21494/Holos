package com.bankvoiceagent.tenant;

import com.bankvoiceagent.industry.IndustryModuleCatalog;
import com.bankvoiceagent.industry.IndustryModuleSummary;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/platform")
public class TenantPlatformController {

    private final IndustryModuleCatalog industryModuleCatalog;
    private final TenantOnboardingService tenantOnboardingService;

    public TenantPlatformController(
            IndustryModuleCatalog industryModuleCatalog,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.industryModuleCatalog = industryModuleCatalog;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    @GetMapping("/industry-modules")
    public List<IndustryModuleSummary> modules() {
        return industryModuleCatalog.summaries();
    }

    @PostMapping("/tenants")
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse onboard(@Valid @RequestBody TenantOnboardingRequest request) {
        return tenantOnboardingService.onboard(request);
    }

    @GetMapping("/tenants")
    public List<TenantResponse> tenants() {
        return tenantOnboardingService.list();
    }

    @GetMapping("/tenants/{tenantId}")
    public TenantResponse tenant(@PathVariable String tenantId) {
        return tenantOnboardingService.get(tenantId);
    }
}
