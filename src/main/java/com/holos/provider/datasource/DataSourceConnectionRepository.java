package com.holos.provider.datasource;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DataSourceConnectionRepository extends JpaRepository<DataSourceConnection, Long> {
    List<DataSourceConnection> findAllByTenantIdOrderByNameAsc(String tenantId);
    Optional<DataSourceConnection> findByTenantIdAndName(String tenantId, String name);
}
