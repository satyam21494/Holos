package com.holos.campaign;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/** Exercises {@link CampaignTargetRepository#lockPendingBatch}'s real JPQL against a real
 * database — the enum-literal comparison in the query string is exactly the kind of typo an
 * in-memory fake would never catch. */
@SpringBootTest
@Transactional
class CampaignTargetRepositoryTest {

    @Autowired
    private CampaignRepository campaignRepository;

    @Autowired
    private CampaignTargetRepository targetRepository;

    @Test
    void claimsOnlyPendingTargetsForTheGivenCampaignInIdOrder() {
        Campaign campaign = campaignRepository.save(new Campaign("acme-bank", "spring-promo", 5));
        Campaign otherCampaign = campaignRepository.save(new Campaign("acme-bank", "other-promo", 5));

        CampaignTarget pending1 = targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000001"));
        CampaignTarget pending2 = targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000002"));
        CampaignTarget calling = targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000003"));
        calling.markCalling("CA-already-dialing");
        targetRepository.save(calling);
        targetRepository.save(new CampaignTarget(otherCampaign.getId(), "+15550000004"));

        var batch = targetRepository.lockPendingBatch(campaign.getId(), PageRequest.of(0, 10));

        assertThat(batch).extracting(CampaignTarget::getId).containsExactly(pending1.getId(), pending2.getId());
    }

    @Test
    void aClaimSizeSmallerThanTheQueueOnlyReturnsThatManyRows() {
        Campaign campaign = campaignRepository.save(new Campaign("acme-bank", "spring-promo", 5));
        targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000001"));
        targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000002"));
        targetRepository.save(new CampaignTarget(campaign.getId(), "+15550000003"));

        var batch = targetRepository.lockPendingBatch(campaign.getId(), PageRequest.of(0, 2));

        assertThat(batch).hasSize(2);
    }
}
