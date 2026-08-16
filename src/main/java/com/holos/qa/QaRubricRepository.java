package com.holos.qa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QaRubricRepository extends JpaRepository<QaRubric, Long> {

    Optional<QaRubric> findByTenantIdAndName(String tenantId, String name);

    List<QaRubric> findByTenantId(String tenantId);
}
