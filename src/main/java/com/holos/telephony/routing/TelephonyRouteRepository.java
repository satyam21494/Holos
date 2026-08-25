package com.holos.telephony.routing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyRouteRepository extends JpaRepository<TelephonyRoute, Long> {
    List<TelephonyRoute> findByTenantIdOrderByPriorityAscCreatedAtAsc(String tenantId);
    Optional<TelephonyRoute> findByTenantIdAndRouteId(String tenantId, String routeId);
}
