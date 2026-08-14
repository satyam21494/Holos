package com.bankvoiceagent.integration;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default notification adapter: records that a message would have been sent, without sending
 * anything. Logs the template id and tenant, never the parameter values, since those carry the
 * customer-specific content.
 */
@Component
@ConditionalOnProperty(name = "agent.integration.notification.provider", havingValue = "logging", matchIfMissing = true)
public class LoggingNotificationAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationAdapter.class);

    @Override
    public NotificationResult send(NotificationRequest request) {
        if (request.templateId() == null || request.templateId().isBlank()) {
            return NotificationResult.failed("An approved template is required.");
        }
        String reference = "ntf_" + UUID.randomUUID();
        log.info("Notification prepared reference={} tenant={} channel={} template={}",
                reference, request.tenantId(), request.channel(), request.templateId());
        return NotificationResult.sent(reference);
    }

    @Override
    public String providerName() {
        return "logging";
    }
}
