package com.bankvoiceagent.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardBlockRepository extends JpaRepository<CardBlockCase, Long> {

    Optional<CardBlockCase> findByCaseId(String caseId);

    Optional<CardBlockCase> findByCaseIdAndTenantId(String caseId, String tenantId);

    List<CardBlockCase> findByTenantIdOrderByCreatedAtDesc(String tenantId, Pageable pageable);

    long countByTenantId(String tenantId);
}
