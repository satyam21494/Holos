package com.bankvoiceagent.industry.workflow;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.industry.IndustryModuleCatalog;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IndustryWorkflowService {

    private final IndustryWorkflowRequestRepository requestRepository;
    private final IndustryModuleCatalog industryModuleCatalog;
    private final TenantOnboardingService tenantOnboardingService;
    private final EventPublisher eventPublisher;

    public IndustryWorkflowService(
            IndustryWorkflowRequestRepository requestRepository,
            IndustryModuleCatalog industryModuleCatalog,
            TenantOnboardingService tenantOnboardingService,
            EventPublisher eventPublisher
    ) {
        this.requestRepository = requestRepository;
        this.industryModuleCatalog = industryModuleCatalog;
        this.tenantOnboardingService = tenantOnboardingService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public IndustryWorkflowResponse create(
            String tenantId,
            IndustryType industry,
            IndustryWorkflowRequest request
    ) {
        validateTenantIndustry(tenantId, industry);
        if (!industryModuleCatalog.moduleFor(industry).workflowKeys().contains(request.workflowKey())) {
            throw new IllegalArgumentException(
                    "Workflow " + request.workflowKey() + " is not registered for " + industry.slug()
            );
        }

        IndustryWorkflowRequestRecord record = requestRepository.save(new IndustryWorkflowRequestRecord(
                "iwr-" + UUID.randomUUID(),
                tenantId,
                industry,
                request.workflowKey(),
                request.customerReference().trim(),
                request.summary().trim(),
                blankToNull(request.externalReference())
        ));
        eventPublisher.publish(DomainEvent.now(
                "IndustryWorkflowRequestCreated",
                record.getRequestId(),
                Map.of(
                        "tenantId", record.getTenantId(),
                        "industry", record.getIndustry().slug(),
                        "workflowKey", record.getWorkflowKey(),
                        "status", record.getStatus().name()
                )
        ));
        return IndustryWorkflowResponse.from(record);
    }

    @Transactional(readOnly = true)
    public List<IndustryWorkflowResponse> list(String tenantId, IndustryType industry) {
        validateTenantIndustry(tenantId, industry);
        return requestRepository.findByTenantIdAndIndustryOrderByCreatedAtDesc(tenantId, industry).stream()
                .map(IndustryWorkflowResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public IndustryWorkflowResponse get(String tenantId, IndustryType industry, String requestId) {
        validateTenantIndustry(tenantId, industry);
        return requestRepository.findByRequestIdAndTenantIdAndIndustry(requestId, tenantId, industry)
                .map(IndustryWorkflowResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Industry workflow request not found: " + requestId));
    }

    private void validateTenantIndustry(String tenantId, IndustryType industry) {
        if (tenantOnboardingService.requireActive(tenantId).getIndustry() != industry) {
            throw new IllegalArgumentException(
                    "Tenant " + tenantId + " is not configured for " + industry.slug()
            );
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
