package com.bankvoiceagent.balance;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BalanceInquiryRepository extends JpaRepository<BalanceInquiryCase, Long> {

    Optional<BalanceInquiryCase> findByInquiryId(String inquiryId);
}
