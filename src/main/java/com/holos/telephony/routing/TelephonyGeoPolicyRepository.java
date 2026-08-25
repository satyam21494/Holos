package com.holos.telephony.routing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyGeoPolicyRepository extends JpaRepository<TelephonyGeoPolicy, Long> {
    List<TelephonyGeoPolicy> findByTenantIdOrderByDirectionAscCountryIsoAscRegionAsc(String tenantId);
}
