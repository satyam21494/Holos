package com.bankvoiceagent.balance;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.VerifiedAuthenticationFixture;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.events.OutboxEventStatus;
import com.bankvoiceagent.service.CustomerAuthService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BalanceInquiryWorkflowServiceTest {

    @Autowired
    private BalanceInquiryWorkflowService workflowService;

    @Autowired
    private BalanceInquiryRepository repository;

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
    void returnsBalanceAfterVerification() {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "balance-workflow-success",
                "+15551002002"
        );
        outboxEventRepository.deleteAll();
        BalanceInquiryResponse response = workflowService.inquire(new BalanceInquiryRequest(
                authentication.customerId(),
                authentication.authenticationId(),
                "balance-workflow-success",
                "SAVINGS"
        ));

        assertThat(response.status()).isEqualTo(BalanceInquiryStatus.COMPLETED);
        assertThat(response.maskedAccountNumber()).isEqualTo("****6789");
        assertThat(response.availableBalance()).isEqualByComparingTo(new BigDecimal("128450.75"));
        assertThat(repository.findByInquiryId(response.inquiryId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("BalanceInquiryCompleted"));
    }

    @Test
    void doesNotReturnBalanceWhenVerificationFails() {
        BalanceInquiryResponse response = workflowService.inquire(new BalanceInquiryRequest(
                "cust_1001",
                "auth_missing",
                "balance-workflow-failed",
                "SAVINGS"
        ));

        assertThat(response.status()).isEqualTo(BalanceInquiryStatus.VERIFICATION_FAILED);
        assertThat(response.availableBalance()).isNull();
        assertThat(response.ledgerBalance()).isNull();
        assertThat(response.message()).contains("Do not disclose balance");
        assertThat(repository.findByInquiryId(response.inquiryId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("BalanceInquiryVerificationFailed"));
    }
}
