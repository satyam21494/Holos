package com.holos.campaign;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignTargetRepository targetRepository;

    public CampaignService(CampaignRepository campaignRepository, CampaignTargetRepository targetRepository) {
        this.campaignRepository = campaignRepository;
        this.targetRepository = targetRepository;
    }

    @Transactional
    public java.util.List<Campaign> listForTenant(String tenantId) {
        return campaignRepository.findByTenantIdOrderByIdDesc(tenantId);
    }

    public Campaign create(String tenantId, String name, List<String> phoneNumbers, int maxConcurrentCalls) {
        Campaign campaign = campaignRepository.save(new Campaign(tenantId, name, maxConcurrentCalls));
        for (String phoneNumber : phoneNumbers) {
            targetRepository.save(new CampaignTarget(campaign.getId(), phoneNumber));
        }
        return campaign;
    }

    public Campaign start(String tenantId, Long campaignId) {
        Campaign campaign = require(tenantId, campaignId);
        campaign.start();
        return campaignRepository.save(campaign);
    }

    public Campaign pause(String tenantId, Long campaignId) {
        Campaign campaign = require(tenantId, campaignId);
        campaign.pause();
        return campaignRepository.save(campaign);
    }

    public Campaign require(String tenantId, Long campaignId) {
        return campaignRepository.findByIdAndTenantId(campaignId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown campaign: " + campaignId));
    }

    public List<CampaignTarget> targetsFor(Long campaignId) {
        return targetRepository.findByCampaignId(campaignId);
    }

    public CampaignConversionSummary summarize(Long campaignId) {
        List<CampaignTarget> targets = targetRepository.findByCampaignId(campaignId);
        long total = targets.size();
        long completed = targets.stream().filter(t -> t.getStatus() == CampaignTargetStatus.COMPLETED).count();
        long converted = targets.stream()
                .filter(t -> t.getOutcome() == CampaignTargetOutcome.ANSWERED_CONVERTED)
                .count();
        return CampaignConversionSummary.of(total, completed, converted);
    }
}
