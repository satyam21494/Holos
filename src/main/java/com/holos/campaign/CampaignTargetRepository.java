package com.holos.campaign;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CampaignTargetRepository extends JpaRepository<CampaignTarget, Long> {

    /** The dial queue's claim query — the same pessimistic-write-locked-batch shape
     * {@code OutboxEventRepository.lockBatchUnsyncedToClickHouse} already established, so two
     * concurrent dispatcher runs can never claim the same target. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select target from CampaignTarget target where target.campaignId = :campaignId "
            + "and target.status = com.holos.campaign.CampaignTargetStatus.PENDING order by target.id asc")
    List<CampaignTarget> lockPendingBatch(@Param("campaignId") Long campaignId, Pageable pageable);

    long countByCampaignIdAndStatus(Long campaignId, CampaignTargetStatus status);

    List<CampaignTarget> findByCampaignId(Long campaignId);

    Optional<CampaignTarget> findByCallSid(String callSid);
}
