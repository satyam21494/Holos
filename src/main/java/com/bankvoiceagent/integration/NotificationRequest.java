package com.bankvoiceagent.integration;

import java.util.Map;

/**
 * @param templateId approved template; the platform never sends model-composed message bodies
 * @param parameters named values substituted into the template
 */
public record NotificationRequest(
        String tenantId,
        String customerReference,
        String channel,
        String templateId,
        Map<String, String> parameters
) {

    public NotificationRequest {
        parameters = parameters == null ? Map.of() : Map.copyOf(parameters);
    }
}
