package com.bankvoiceagent.card;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardBlockRepository extends JpaRepository<CardBlockCase, Long> {

    Optional<CardBlockCase> findByCaseId(String caseId);
}
