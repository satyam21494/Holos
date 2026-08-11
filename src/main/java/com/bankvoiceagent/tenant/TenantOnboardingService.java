package com.bankvoiceagent.tenant;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.industry.IndustryModuleCatalog;
import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TenantOnboardingService {

    private static final String DEFAULT_TIMEZONE = "UTC";
    private static final String DEFAULT_LANGUAGE = "en-IN";

    private final TenantRepository tenantRepository;
    private final IndustryModuleCatalog industryModuleCatalog;
    private final EventPublisher eventPublisher;

    public TenantOnboardingService(
            TenantRepository tenantRepository,
            IndustryModuleCatalog industryModuleCatalog,
            EventPublisher eventPublisher
    ) {
        this.tenantRepository = tenantRepository;
        this.industryModuleCatalog = industryModuleCatalog;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TenantResponse onboard(TenantOnboardingRequest request) {
        String tenantId = request.tenantId().trim().toLowerCase(Locale.ROOT);
        IndustryType industry = request.industry();
        industryModuleCatalog.moduleFor(industry);
        if (tenantRepository.existsByTenantId(tenantId)) {
            throw new IllegalArgumentException("A tenant with id already exists: " + tenantId);
        }

        TenantRecord tenant = new TenantRecord(
                tenantId,
                request.displayName().trim(),
                industry,
                defaultIfBlank(request.timezone(), DEFAULT_TIMEZONE),
                defaultIfBlank(request.defaultLanguage(), DEFAULT_LANGUAGE),
                blankToNull(request.ownerEmail())
        );
        try {
            TenantRecord saved = tenantRepository.save(tenant);
            eventPublisher.publish(DomainEvent.now(
                    "TenantOnboarded",
                    saved.getTenantId(),
                    java.util.Map.of(
                            "tenantId", saved.getTenantId(),
                            "industry", saved.getIndustry().slug(),
                            "status", saved.getStatus().name()
                    )
            ));
            return TenantResponse.from(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("A tenant with id already exists: " + tenantId, exception);
        }
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> list() {
        return tenantRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(TenantResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TenantResponse get(String tenantId) {
        return tenantRepository.findByTenantId(tenantId)
                .map(TenantResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + tenantId));
    }

    @Transactional(readOnly = true)
    public TenantRecord requireActive(String tenantId) {
        return tenantRepository.findByTenantId(tenantId)
                .filter(tenant -> tenant.getStatus() == TenantStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Active tenant not found: " + tenantId));
    }

    private String defaultIfBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
