package com.holos.billing;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingPaymentEventService {

    private final BillingPaymentEventRepository repository;
    private final BillingInvoiceRepository invoiceRepository;

    public BillingPaymentEventService(BillingPaymentEventRepository repository, BillingInvoiceRepository invoiceRepository) {
        this.repository = repository;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public BillingPaymentEvent record(String tenantId, BillingPaymentEventRequest request) {
        if (request.invoiceId() != null && invoiceRepository.findByIdAndTenantId(request.invoiceId(), tenantId).isEmpty()) {
            throw new EntityNotFoundException("Invoice not found: " + request.invoiceId());
        }
        return repository.save(new BillingPaymentEvent(tenantId, request.invoiceId(), request.provider(),
                request.providerPaymentId(), request.amountPaise(), request.status(), request.failureCode(), request.failureMessage()));
    }

    @Transactional(readOnly = true)
    public List<BillingPaymentEvent> list(String tenantId) {
        return repository.findByTenantIdOrderByOccurredAtDesc(tenantId);
    }

    @Transactional
    public BillingPaymentEvent retry(String tenantId, Long id) {
        BillingPaymentEvent event = repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Payment event not found: " + id));
        event.retry();
        return event;
    }

    @Transactional
    public BillingPaymentEvent resolve(String tenantId, Long id) {
        BillingPaymentEvent event = repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Payment event not found: " + id));
        event.resolve();
        return event;
    }
}
