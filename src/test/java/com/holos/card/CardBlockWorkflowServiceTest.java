package com.holos.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.auth.CustomerAuthenticationView;
import jakarta.persistence.EntityNotFoundException;
import com.holos.auth.VerifiedAuthenticationFixture;
import com.holos.events.OutboxEventRepository;
import com.holos.events.OutboxEventStatus;
import com.holos.service.CustomerAuthService;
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

    @Test
    void unblockReversesARealBlockedCase() {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService, "card-workflow-unblock", "+15551001002");
        CardBlockResponse blocked = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                authentication.customerId(), authentication.authenticationId(),
                "card-workflow-unblock", "Customer reported stolen card"));
        outboxEventRepository.deleteAll();

        CardBlockResponse unblocked = cardBlockWorkflowService.unblockCard(blocked.caseId(), "test-operator");

        assertThat(unblocked.status()).isEqualTo(CardBlockStatus.UNBLOCKED);
        assertThat(repository.findByCaseId(blocked.caseId()).orElseThrow().getStatus())
                .isEqualTo(CardBlockStatus.UNBLOCKED);
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.getType()).isEqualTo("CardUnblocked");
                    assertThat(event.getPayloadJson()).contains("test-operator");
                });
    }

    @Test
    void unblockRejectsACaseThatWasNeverBlocked() {
        CardBlockResponse failedVerification = cardBlockWorkflowService.blockCard(new CardBlockRequest(
                "cust_1002", "auth_missing", "card-workflow-unblock-rejected", "Customer reported stolen card"));

        assertThatThrownBy(() -> cardBlockWorkflowService.unblockCard(failedVerification.caseId(), "test-operator"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("VERIFICATION_FAILED");
    }

    @Test
    void unblockRejectsAnUnknownCaseId() {
        assertThatThrownBy(() -> cardBlockWorkflowService.unblockCard("cb_does-not-exist", "test-operator"))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
