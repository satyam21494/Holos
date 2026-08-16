package com.holos.postcall;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostCallAnalysisSchemaRepository extends JpaRepository<PostCallAnalysisSchema, Long> {

    Optional<PostCallAnalysisSchema> findByTenantIdAndName(String tenantId, String name);

    List<PostCallAnalysisSchema> findByTenantId(String tenantId);
}
