package com.bankvoiceagent.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.VerifiedAuthenticationFixture;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.events.OutboxEventStatus;
import com.bankvoiceagent.service.CustomerAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class CardBlockWorkflowServiceTest {

    @Autowired
    private CardBlockWorkflowService cardBlockWorkflowService;

    @Autowired
    private CardBlockRepository repository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private CustomerAuthService customerAuthService;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    void blocksCardAfterVerification() {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "card-workflow-success",
                "+15551001001"
        );
        outboxEventRepository.deleteAll();
        CardBlockResponse response = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                authentication.customerId(),
                authentication.authenticationId(),
                "card-workflow-success",
                "Customer reported stolen card"
        ));

        assertThat(response.status()).isEqualTo(CardBlockStatus.BLOCKED);
        assertThat(response.maskedCardReference()).isEqualTo("**** **** **** 4242");
        assertThat(repository.findByCaseId(response.caseId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("CardBlocked"));
    }

    @Test
    void marksCaseForHumanTransferWhenVerificationFails() {
        CardBlockResponse response = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust_1001",
                "auth_missing",
                "card-workflow-failed",
                "Customer reported stolen card"
        ));

        assertThat(response.status()).isEqualTo(CardBlockStatus.VERIFICATION_FAILED);
        assertThat(response.message()).contains("Transfer this call");
        assertThat(repository.findByCaseId(response.caseId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("CardBlockVerificationFailed"));
    }
}
