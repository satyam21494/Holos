package com.bankvoiceagent.billpay;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillPaymentRepository extends JpaRepository<BillPaymentCase, Long> {

    Optional<BillPaymentCase> findByCaseId(String caseId);

    List<BillPaymentCase> findByCustomerIdOrderByCreatedAtDesc(String customerId);
}
