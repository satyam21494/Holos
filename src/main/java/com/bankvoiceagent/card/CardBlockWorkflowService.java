package com.bankvoiceagent.card;

import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.service.CustomerAuthService;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardBlockWorkflowService {

    private final CardBlockRepository repository;
    private final CustomerAuthService customerAuthService;
    private final BankCardClient bankCardClient;
    private final EventPublisher eventPublisher;

    public CardBlockWorkflowService(
            CardBlockRepository repository,
            CustomerAuthService customerAuthService,
            BankCardClient bankCardClient,
            EventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.bankCardClient = bankCardClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CardBlockResponse blockCard(CardBlockRequest request) {
        CardBlockCase cardBlockCase = repository.save(new CardBlockCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                request.reason()
        ));

        if (!customerAuthService.isVerified(
                request.authenticationSessionId(),
                request.customerId(),
                request.callSessionId()
        )) {
            cardBlockCase.markVerificationFailed();
            publish("CardBlockVerificationFailed", cardBlockCase);
            return CardBlockResponse.from(
                    cardBlockCase,
                    "Verification failed. Transfer this call to a human banker."
            );
        }

        String maskedCardReference = bankCardClient.blockPrimaryCard(request.customerId(), request.reason());
        cardBlockCase.markBlocked(maskedCardReference);
        publish("CardBlocked", cardBlockCase);
        return CardBlockResponse.from(
                cardBlockCase,
                "Card blocked successfully. A replacement workflow can be started next."
        );
    }

    @Transactional(readOnly = true)
    public CardBlockResponse getCase(String caseId) {
        CardBlockCase cardBlockCase = repository.findByCaseId(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Card block case not found: " + caseId));
        return CardBlockResponse.from(cardBlockCase, "Case loaded.");
    }

    private void publish(String type, CardBlockCase cardBlockCase) {
        eventPublisher.publish(DomainEvent.now(
                type,
                cardBlockCase.getCaseId(),
                Map.of(
                        "customerId", cardBlockCase.getCustomerId(),
                        "status", cardBlockCase.getStatus().name()
                )
        ));
    }
}
