package com.bankvoiceagent.balance;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.service.CustomerAuthService;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BalanceInquiryWorkflowService {

    private final BalanceInquiryRepository repository;
    private final CustomerAuthService customerAuthService;
    private final BankAccountClient bankAccountClient;
    private final EventPublisher eventPublisher;

    public BalanceInquiryWorkflowService(
            BalanceInquiryRepository repository,
            CustomerAuthService customerAuthService,
            BankAccountClient bankAccountClient,
            EventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.bankAccountClient = bankAccountClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public BalanceInquiryResponse inquire(BalanceInquiryRequest request) {
        BalanceInquiryCase inquiryCase = repository.save(new BalanceInquiryCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                request.accountType()
        ));

        if (!customerAuthService.isVerified(
                request.authenticationSessionId(),
                request.customerId(),
                request.callSessionId()
        )) {
            inquiryCase.markVerificationFailed();
            publish("BalanceInquiryVerificationFailed", inquiryCase);
            return BalanceInquiryResponse.from(
                    inquiryCase,
                    "Verification failed. Do not disclose balance information. Transfer this call to a human banker."
            );
        }

        AccountBalance balance = bankAccountClient.getBalance(request.customerId(), request.accountType());
        inquiryCase.markCompleted(balance);
        publish("BalanceInquiryCompleted", inquiryCase);
        return BalanceInquiryResponse.from(
                inquiryCase,
                "Balance inquiry completed. Share only the masked account reference and balance shown in this response."
        );
    }

    @Transactional(readOnly = true)
    public BalanceInquiryResponse getInquiry(String inquiryId) {
        BalanceInquiryCase inquiryCase = repository.findByInquiryId(inquiryId)
                .orElseThrow(() -> new EntityNotFoundException("Balance inquiry not found: " + inquiryId));
        return BalanceInquiryResponse.from(inquiryCase, "Inquiry loaded.");
    }

    private void publish(String type, BalanceInquiryCase inquiryCase) {
        eventPublisher.publish(DomainEvent.now(
                type,
                inquiryCase.getInquiryId(),
                Map.of(
                        "customerId", inquiryCase.getCustomerId(),
                        "accountType", inquiryCase.getAccountType(),
                        "status", inquiryCase.getStatus().name()
                )
        ));
    }
}
