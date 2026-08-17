package com.holos.campaign;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    Optional<Campaign> findByIdAndTenantId(Long id, String tenantId);

    List<Campaign> findByStatus(CampaignStatus status);
}
