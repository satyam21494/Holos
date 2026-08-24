package com.holos.campaign;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.holos.operations.Contact;
import com.holos.operations.ContactConsentStatus;
import com.holos.operations.ContactRepository;
import com.holos.operations.DncStatus;

@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignTargetRepository targetRepository;
    private final ContactRepository contactRepository;

    public CampaignService(CampaignRepository campaignRepository, CampaignTargetRepository targetRepository, ContactRepository contactRepository) {
        this.campaignRepository = campaignRepository; this.targetRepository = targetRepository; this.contactRepository = contactRepository;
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

    @Transactional
    public int addContacts(String tenantId, Long campaignId, List<String> contactIds) {
        require(tenantId, campaignId);
        int added = 0;
        for (String contactId : contactIds == null ? List.<String>of() : contactIds) {
            Contact contact = contactRepository.findByTenantIdAndContactId(tenantId, contactId)
                    .orElseThrow(() -> new EntityNotFoundException("Unknown contact: " + contactId));
            if (contact.getConsentStatus() == ContactConsentStatus.WITHDRAWN || contact.getDncStatus() == DncStatus.BLOCKED) continue;
            targetRepository.save(new CampaignTarget(campaignId, contact.getPhoneNumber())); added++;
        }
        return added;
    }

    public CampaignProgress progress(Long campaignId) {
        List<CampaignTarget> targets = targetsFor(campaignId);
        long completed = targets.stream().filter(target -> target.getStatus() == CampaignTargetStatus.COMPLETED).count();
        long calling = targets.stream().filter(target -> target.getStatus() == CampaignTargetStatus.CALLING).count();
        long failed = targets.stream().filter(target -> target.getStatus() == CampaignTargetStatus.FAILED).count();
        return new CampaignProgress(targets.size(), completed, calling, failed, targets.isEmpty() ? 0 : (double) completed / targets.size());
    }

    public record CampaignProgress(long total, long completed, long calling, long failed, double completionRate) {}
}
