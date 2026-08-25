package com.holos.provider.calendar;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalendarConnectionRepository extends JpaRepository<CalendarConnection, Long> {
    Optional<CalendarConnection> findByTenantId(String tenantId);
    Optional<CalendarConnection> findByTenantIdAndEnabledTrue(String tenantId);
}
