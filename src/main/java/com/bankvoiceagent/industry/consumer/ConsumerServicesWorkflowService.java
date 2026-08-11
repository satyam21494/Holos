package com.bankvoiceagent.industry.consumer;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tenant.TenantRecord;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsumerServicesWorkflowService {

    private final ConsumerServiceRequestRepository requestRepository;
    private final TenantOnboardingService tenantOnboardingService;
    private final EventPublisher eventPublisher;

    public ConsumerServicesWorkflowService(
            ConsumerServiceRequestRepository requestRepository,
            TenantOnboardingService tenantOnboardingService,
            EventPublisher eventPublisher
    ) {
        this.requestRepository = requestRepository;
        this.tenantOnboardingService = tenantOnboardingService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ConsumerServiceRequestResponse create(
            String tenantId,
            ConsumerServiceRequestRequest request
    ) {
        requireConsumerServicesTenant(tenantId);
        ConsumerServiceRequestRecord record = requestRepository.save(new ConsumerServiceRequestRecord(
                "csr-" + UUID.randomUUID(),
                tenantId,
                request.customerReference().trim(),
                request.type(),
                request.summary().trim(),
                blankToNull(request.externalReference())
        ));
        eventPublisher.publish(DomainEvent.now(
                "ConsumerServiceRequestCreated",
                record.getRequestId(),
                Map.of(
                        "tenantId", record.getTenantId(),
                        "type", record.getType().name(),
                        "status", record.getStatus().name()
                )
        ));
        return ConsumerServiceRequestResponse.from(record);
    }

    @Transactional(readOnly = true)
    public List<ConsumerServiceRequestResponse> list(String tenantId) {
        requireConsumerServicesTenant(tenantId);
        return requestRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(ConsumerServiceRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConsumerServiceRequestResponse get(String tenantId, String requestId) {
        requireConsumerServicesTenant(tenantId);
        return requestRepository.findByRequestIdAndTenantId(requestId, tenantId)
                .map(ConsumerServiceRequestResponse::from)
                .orElseThrow(() -> new IllegalArgumentException("Consumer service request not found: " + requestId));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void requireConsumerServicesTenant(String tenantId) {
        TenantRecord tenant = tenantOnboardingService.requireActive(tenantId);
        if (tenant.getIndustry() != IndustryType.CONSUMER_SERVICES) {
            throw new IllegalArgumentException("Tenant " + tenantId + " is not configured for consumer-services");
        }
    }
}
