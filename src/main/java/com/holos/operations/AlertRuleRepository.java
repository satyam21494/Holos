package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
    List<AlertRule> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<AlertRule> findByTenantIdAndRuleId(String tenantId, String ruleId);
}
