package com.bankvoiceagent.loan;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanEmiInquiryRepository extends JpaRepository<LoanEmiInquiryCase, Long> {

    Optional<LoanEmiInquiryCase> findByInquiryId(String inquiryId);
}
