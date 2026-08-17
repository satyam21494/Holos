package com.holos.campaign;

import java.util.List;

public record CreateCampaignRequest(String name, List<String> phoneNumbers, int maxConcurrentCalls) {
}
