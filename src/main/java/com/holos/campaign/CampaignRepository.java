package com.holos.campaign;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    Optional<Campaign> findByIdAndTenantId(Long id, String tenantId);

    /** Every campaign a tenant owns, newest first. Added because {@code CampaignController} had
     * only get-by-id: without this there was no way for any client to discover the ids it needed,
     * so a tenant could create campaigns and then never see them again. Found while building the
     * operations console (2026-08-20 frontend audit). */
    List<Campaign> findByTenantIdOrderByIdDesc(String tenantId);

    List<Campaign> findByStatus(CampaignStatus status);
}
