package com.bankvoiceagent.loan;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.service.CustomerAuthService;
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

    public LoanEmiInquiryWorkflowService(
            LoanEmiInquiryRepository repository,
            CustomerAuthService customerAuthService,
            BankLoanClient bankLoanClient,
            EventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.bankLoanClient = bankLoanClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public LoanEmiInquiryResponse inquire(LoanEmiInquiryRequest request) {
        LoanEmiInquiryCase inquiryCase = repository.save(new LoanEmiInquiryCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                request.loanType()
        ));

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
        eventPublisher.publish(DomainEvent.now(
                type,
                inquiryCase.getInquiryId(),
                Map.of(
                        "customerId", inquiryCase.getCustomerId(),
                        "loanType", inquiryCase.getLoanType(),
                        "status", inquiryCase.getStatus().name()
                )
        ));
    }
}
