package com.holos.card;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.service.CustomerAuthService;
import com.holos.tenant.context.WorkflowTenantResolver;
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
    private final WorkflowTenantResolver workflowTenantResolver;

    public CardBlockWorkflowService(
            CardBlockRepository repository,
            CustomerAuthService customerAuthService,
            BankCardClient bankCardClient,
            EventPublisher eventPublisher,
            WorkflowTenantResolver workflowTenantResolver
    ) {
        this.repository = repository;
        this.customerAuthService = customerAuthService;
        this.bankCardClient = bankCardClient;
        this.eventPublisher = eventPublisher;
        this.workflowTenantResolver = workflowTenantResolver;
    }

    @Transactional
    public CardBlockResponse blockCard(CardBlockRequest request) {
        CardBlockCase cardBlockCase = new CardBlockCase(
                request.customerId(),
                request.callSessionId(),
                request.authenticationSessionId(),
                request.reason()
        );
        cardBlockCase.assignTenant(workflowTenantResolver.resolve(request.callSessionId()));
        repository.save(cardBlockCase);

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

    /** Platform-staff-only reversal of a false-positive block -- see {@link
     * BankCardClient#unblockPrimaryCard}'s own javadoc for why this never existed before: {@link
     * #blockCard} had no counterpart, so a genuinely wrong block could only ever be corrected by a
     * database edit. Only {@link CardBlockStatus#BLOCKED} cases are reversible -- one that never
     * blocked (verification failed) or was already escalated to a human has nothing to reverse. */
    @Transactional
    public CardBlockResponse unblockCard(String caseId, String unblockedBy) {
        CardBlockCase cardBlockCase = repository.findByCaseId(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Card block case not found: " + caseId));
        if (cardBlockCase.getStatus() != CardBlockStatus.BLOCKED) {
            throw new IllegalStateException(
                    "Only a BLOCKED case can be unblocked; " + caseId + " is " + cardBlockCase.getStatus());
        }
        bankCardClient.unblockPrimaryCard(cardBlockCase.getCustomerId());
        cardBlockCase.markUnblocked();
        eventPublisher.publish(DomainEvent.forTenant(
                "CardUnblocked",
                cardBlockCase.getCaseId(),
                cardBlockCase.getTenantId(),
                Map.of(
                        "customerId", cardBlockCase.getCustomerId(),
                        "status", cardBlockCase.getStatus().name(),
                        "unblockedBy", unblockedBy
                )
        ));
        return CardBlockResponse.from(cardBlockCase, "Card unblocked. The customer's card is active again.");
    }

    private void publish(String type, CardBlockCase cardBlockCase) {
        eventPublisher.publish(DomainEvent.forTenant(
                type,
                cardBlockCase.getCaseId(),
                cardBlockCase.getTenantId(),
                Map.of(
                        "customerId", cardBlockCase.getCustomerId(),
                        "status", cardBlockCase.getStatus().name()
                )
        ));
    }
}
