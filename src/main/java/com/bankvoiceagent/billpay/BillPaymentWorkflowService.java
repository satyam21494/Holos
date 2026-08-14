package com.bankvoiceagent.billpay;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.service.CustomerAuthService;
import com.bankvoiceagent.tenant.context.WorkflowTenantResolver;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillPaymentWorkflowService {

    private final BillPaymentRepository repository;
    private final CustomerAuthService customerAuthService;
    private final BillerClient billerClient;
    private final EventPublisher eventPublisher;
    private final WorkflowTenantResolver workflowTenantResolver;

    public BillPaymentWorkflowService(
            BillPaymentRepository repository,
            CustomerAuthService customerAuthService,
            BillerClient billerClient,
            EventPublisher eventPublisher,
            WorkflowTenantResolver workflowTenantResolver
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.billerClient = billerClient;
        this.eventPublisher = eventPublisher;
        this.workflowTenantResolver = workflowTenantResolver;
    }

    @Transactional
    public BillPaymentResponse fetchBill(BillPaymentRequest request) {
        BillerCategory category = BillerCategory.from(request.category());
        BillPaymentCase billPaymentCase = new BillPaymentCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                category,
                blankToNull(request.consumerReference())
        );
        billPaymentCase.assignTenant(workflowTenantResolver.resolve(request.callSessionId()));
        repository.save(billPaymentCase);

        if (!verified(request)) {
            billPaymentCase.markVerificationFailed();
            publish("BillFetchVerificationFailed", billPaymentCase);
            return BillPaymentResponse.from(billPaymentCase, "Verification failed. Transfer this call to a human agent.");
        }

        BillDetails bill = billerClient.fetchBill(category, billPaymentCase.getConsumerReference());
        billPaymentCase.markFetched(bill.billerName(), bill.amount(), bill.currency(), bill.dueDate());
        publish("BillFetched", billPaymentCase);
        return BillPaymentResponse.from(
                billPaymentCase,
                "Your " + category.name().toLowerCase().replace('_', ' ') + " bill from " + bill.billerName()
                        + " is " + bill.amount() + " " + bill.currency() + ", due " + bill.dueDate() + "."
        );
    }

    @Transactional
    public BillPaymentResponse payBill(BillPaymentRequest request) {
        BillerCategory category = BillerCategory.from(request.category());
        BillPaymentCase billPaymentCase = new BillPaymentCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                category,
                blankToNull(request.consumerReference())
        );
        billPaymentCase.assignTenant(workflowTenantResolver.resolve(request.callSessionId()));
        repository.save(billPaymentCase);

        if (!verified(request)) {
            billPaymentCase.markVerificationFailed();
            publish("BillPaymentVerificationFailed", billPaymentCase);
            return BillPaymentResponse.from(billPaymentCase, "Verification failed. Transfer this call to a human agent.");
        }

        BillDetails bill = billerClient.fetchBill(category, billPaymentCase.getConsumerReference());
        billPaymentCase.markFetched(bill.billerName(), bill.amount(), bill.currency(), bill.dueDate());

        String paymentReference = billerClient.pay(category, billPaymentCase.getConsumerReference(), bill);
        billPaymentCase.markPaid(paymentReference);
        publish("BillPaid", billPaymentCase);
        return BillPaymentResponse.from(
                billPaymentCase,
                "Paid " + bill.amount() + " " + bill.currency() + " to " + bill.billerName()
                        + ". Your payment reference is " + paymentReference + "."
        );
    }

    @Transactional(readOnly = true)
    public BillPaymentResponse getCase(String caseId) {
        BillPaymentCase billPaymentCase = repository.findByCaseId(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Bill payment case not found: " + caseId));
        return BillPaymentResponse.from(billPaymentCase, "Case loaded.");
    }

    @Transactional(readOnly = true)
    public List<BillPaymentResponse> listByCustomer(String customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(billPaymentCase -> BillPaymentResponse.from(billPaymentCase, "Case loaded."))
                .toList();
    }

    private boolean verified(BillPaymentRequest request) {
        return customerAuthService.isVerified(
                request.authenticationSessionId(),
                request.customerId(),
                request.callSessionId()
        );
    }

    private void publish(String type, BillPaymentCase billPaymentCase) {
        eventPublisher.publish(DomainEvent.forTenant(
                type,
                billPaymentCase.getCaseId(),
                billPaymentCase.getTenantId(),
                Map.of(
                        "customerId", billPaymentCase.getCustomerId(),
                        "category", billPaymentCase.getCategory().name(),
                        "status", billPaymentCase.getStatus().name()
                )
        ));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
