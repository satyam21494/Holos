package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentVersionReviewRepository extends JpaRepository<AgentVersionReview, Long> {

    List<AgentVersionReview> findByTenantIdAndVersionIdOrderByCreatedAtDescIdDesc(String tenantId, String versionId);

    Optional<AgentVersionReview> findFirstByTenantIdAndVersionIdOrderByCreatedAtDescIdDesc(String tenantId, String versionId);
}
