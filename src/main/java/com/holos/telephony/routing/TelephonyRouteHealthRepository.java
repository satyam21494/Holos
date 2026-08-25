package com.holos.telephony.routing;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyRouteHealthRepository extends JpaRepository<TelephonyRouteHealthSample, Long> {
    Optional<TelephonyRouteHealthSample> findTopByTenantIdAndRouteIdOrderByMeasuredAtDesc(String tenantId, String routeId);
}
