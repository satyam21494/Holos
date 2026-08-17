package com.holos.campaign;

import java.time.Instant;

public record CampaignResponse(
        Long id,
        String name,
        CampaignStatus status,
        int maxConcurrentCalls,
        Instant createdAt
) {

    public static CampaignResponse from(Campaign campaign) {
        return new CampaignResponse(
                campaign.getId(),
                campaign.getName(),
                campaign.getStatus(),
                campaign.getMaxConcurrentCalls(),
                campaign.getCreatedAt()
        );
    }
}
