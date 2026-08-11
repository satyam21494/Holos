package com.bankvoiceagent.loan;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.VerifiedAuthenticationFixture;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.events.OutboxEventStatus;
import com.bankvoiceagent.service.CustomerAuthService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LoanEmiInquiryWorkflowServiceTest {

    @Autowired
    private LoanEmiInquiryWorkflowService workflowService;

    @Autowired
    private LoanEmiInquiryRepository repository;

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
    void returnsLoanEmiDetailsAfterVerification() {
        CustomerAuthenticationView authentication = VerifiedAuthenticationFixture.create(
                customerAuthService,
                "loan-workflow-success",
                "+15551003003"
        );
        outboxEventRepository.deleteAll();
        LoanEmiInquiryResponse response = workflowService.inquire(new LoanEmiInquiryRequest(
                authentication.customerId(),
                authentication.authenticationId(),
                "loan-workflow-success",
                "HOME_LOAN"
        ));

        assertThat(response.status()).isEqualTo(LoanEmiInquiryStatus.COMPLETED);
        assertThat(response.maskedLoanAccountNumber()).isEqualTo("****2222");
        assertThat(response.nextEmiAmount()).isEqualByComparingTo(new BigDecimal("42150.00"));
        assertThat(response.nextDueDate()).isEqualTo(LocalDate.of(2026, 8, 5));
        assertThat(repository.findByInquiryId(response.inquiryId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("LoanEmiInquiryCompleted"));
    }

    @Test
    void doesNotReturnLoanDetailsWhenVerificationFails() {
        LoanEmiInquiryResponse response = workflowService.inquire(new LoanEmiInquiryRequest(
                "cust_1001",
                "auth_missing",
                "loan-workflow-failed",
                "HOME_LOAN"
        ));

        assertThat(response.status()).isEqualTo(LoanEmiInquiryStatus.VERIFICATION_FAILED);
        assertThat(response.nextEmiAmount()).isNull();
        assertThat(response.outstandingPrincipal()).isNull();
        assertThat(response.message()).contains("Do not disclose loan");
        assertThat(repository.findByInquiryId(response.inquiryId())).isPresent();
        assertThat(outboxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .singleElement()
                .satisfies(event -> assertThat(event.getType()).isEqualTo("LoanEmiInquiryVerificationFailed"));
    }
}
