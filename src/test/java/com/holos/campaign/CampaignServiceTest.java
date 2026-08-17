package com.holos.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CampaignServiceTest {

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private CampaignTargetRepository targetRepository;

    @Test
    void createQueuesOneTargetPerPhoneNumber() {
        Campaign campaign = campaignService.create(
                "acme-bank", "spring-promo", List.of("+15550000001", "+15550000002"), 3);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
        List<CampaignTarget> targets = campaignService.targetsFor(campaign.getId());
        assertThat(targets).extracting(CampaignTarget::getPhoneNumber)
                .containsExactlyInAnyOrder("+15550000001", "+15550000002");
        assertThat(targets).allMatch(t -> t.getStatus() == CampaignTargetStatus.PENDING);
    }

    @Test
    void startMovesADraftCampaignToRunning() {
        Campaign campaign = campaignService.create("acme-bank", "spring-promo", List.of("+15550000001"), 3);

        Campaign started = campaignService.start("acme-bank", campaign.getId());

        assertThat(started.getStatus()).isEqualTo(CampaignStatus.RUNNING);
    }

    @Test
    void pauseMovesARunningCampaignToPaused() {
        Campaign campaign = campaignService.create("acme-bank", "spring-promo", List.of("+15550000001"), 3);
        campaignService.start("acme-bank", campaign.getId());

        Campaign paused = campaignService.pause("acme-bank", campaign.getId());

        assertThat(paused.getStatus()).isEqualTo(CampaignStatus.PAUSED);
    }

    @Test
    void requireRejectsACampaignBelongingToAnotherTenant() {
        Campaign campaign = campaignService.create("acme-bank", "spring-promo", List.of("+15550000001"), 3);

        assertThatThrownBy(() -> campaignService.require("other-bank", campaign.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void summarizeReturnsNullConversionRateWhenNothingHasCompleted() {
        Campaign campaign = campaignService.create("acme-bank", "spring-promo", List.of("+15550000001"), 3);

        CampaignConversionSummary summary = campaignService.summarize(campaign.getId());

        assertThat(summary.totalTargets()).isEqualTo(1);
        assertThat(summary.completedTargets()).isZero();
        assertThat(summary.conversionRate()).isNull();
    }

    @Test
    void summarizeComputesConversionRateFromResolvedTargets() {
        Campaign campaign = campaignService.create(
                "acme-bank", "spring-promo", List.of("+15550000001", "+15550000002"), 3);
        List<CampaignTarget> targets = campaignService.targetsFor(campaign.getId());
        targets.get(0).resolve(CampaignTargetOutcome.ANSWERED_CONVERTED);
        targets.get(1).resolve(CampaignTargetOutcome.ANSWERED_NOT_CONVERTED);
        targetRepository.saveAll(targets);

        CampaignConversionSummary summary = campaignService.summarize(campaign.getId());

        assertThat(summary.completedTargets()).isEqualTo(2);
        assertThat(summary.convertedTargets()).isEqualTo(1);
        assertThat(summary.conversionRate()).isEqualTo(0.5);
    }
}
