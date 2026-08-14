package com.bankvoiceagent.loan;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.service.CustomerAuthService;
import com.bankvoiceagent.tenant.context.WorkflowTenantResolver;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanEmiInquiryWorkflowService {

    private final LoanEmiInquiryRepository repository;
    private final CustomerAuthService customerAuthService;
    private final BankLoanClient bankLoanClient;
    private final EventPublisher eventPublisher;
    private final WorkflowTenantResolver workflowTenantResolver;

    public LoanEmiInquiryWorkflowService(
            LoanEmiInquiryRepository repository,
            CustomerAuthService customerAuthService,
            BankLoanClient bankLoanClient,
            EventPublisher eventPublisher,
            WorkflowTenantResolver workflowTenantResolver
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.bankLoanClient = bankLoanClient;
        this.eventPublisher = eventPublisher;
        this.workflowTenantResolver = workflowTenantResolver;
    }

    @Transactional
    public LoanEmiInquiryResponse inquire(LoanEmiInquiryRequest request) {
        LoanEmiInquiryCase inquiryCase = new LoanEmiInquiryCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                request.loanType()
        );
        inquiryCase.assignTenant(workflowTenantResolver.resolve(request.callSessionId()));
        repository.save(inquiryCase);

        if (!customerAuthService.isVerified(
                request.authenticationSessionId(),
                request.customerId(),
                request.callSessionId()
        )) {
            inquiryCase.markVerificationFailed();
            publish("LoanEmiInquiryVerificationFailed", inquiryCase);
            return LoanEmiInquiryResponse.from(
                    inquiryCase,
                    "Verification failed. Do not disclose loan information. Transfer this call to a human banker."
            );
        }

        LoanEmiSnapshot snapshot = bankLoanClient.getEmiSnapshot(request.customerId(), request.loanType());
        inquiryCase.markCompleted(snapshot);
        publish("LoanEmiInquiryCompleted", inquiryCase);
        return LoanEmiInquiryResponse.from(
                inquiryCase,
                "Loan EMI inquiry completed. Share only the masked loan reference and EMI details shown in this response."
        );
    }

    @Transactional(readOnly = true)
    public LoanEmiInquiryResponse getInquiry(String inquiryId) {
        LoanEmiInquiryCase inquiryCase = repository.findByInquiryId(inquiryId)
                .orElseThrow(() -> new EntityNotFoundException("Loan EMI inquiry not found: " + inquiryId));
        return LoanEmiInquiryResponse.from(inquiryCase, "Inquiry loaded.");
    }

    private void publish(String type, LoanEmiInquiryCase inquiryCase) {
        eventPublisher.publish(DomainEvent.forTenant(
                type,
                inquiryCase.getInquiryId(),
                inquiryCase.getTenantId(),
                Map.of(
                        "customerId", inquiryCase.getCustomerId(),
                        "loanType", inquiryCase.getLoanType(),
                        "status", inquiryCase.getStatus().name()
                )
        ));
    }
}
