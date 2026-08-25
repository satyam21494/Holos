package com.holos.telephony.routing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyRouteDecisionRepository extends JpaRepository<TelephonyRouteDecision, Long> {
    List<TelephonyRouteDecision> findTop100ByTenantIdOrderByCreatedAtDesc(String tenantId);
}
