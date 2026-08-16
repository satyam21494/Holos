package com.holos.postcall;

import com.holos.tools.custom.WebhookInvocationException;
import com.holos.tools.custom.WebhookToolInvoker;
import com.holos.tools.custom.WebhookToolResult;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drains {@code PENDING} {@link PostCallAnalysisDelivery} rows to their configured webhook —
 * structurally {@code KafkaOutboxRelay} applied to a different destination and a different transport.
 * Disabled by default, the same opt-in discipline every scheduled relay and every new provider
 * integration in this codebase already follows; delivery rows accumulate harmlessly (and
 * durably — nothing is lost) until an operator turns this on.
 *
 * <p>Reuses {@link WebhookToolInvoker} for the actual HTTP call rather than a third independent
 * SSRF-guarded POST implementation — the address-validation risk a tenant-configured webhook poses
 * is identical to a custom tool's endpoint, and {@code WebhookToolInvoker} already closes it. What
 * this class adds on top is exactly what {@code WebhookToolInvoker} deliberately does not do itself:
 * durable retry bookkeeping across attempts, on a schedule, instead of once, synchronously, per call.
 */
@Component
@ConditionalOnProperty(prefix = "agent.post-call.delivery", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(PostCallAnalysisDeliveryProperties.class)
public class PostCallAnalysisDeliveryRelay {

    private static final Logger log = LoggerFactory.getLogger(PostCallAnalysisDeliveryRelay.class);

    private final PostCallAnalysisDeliveryRepository repository;
    private final WebhookToolInvoker webhookToolInvoker;
    private final PostCallAnalysisDeliveryProperties properties;

    public PostCallAnalysisDeliveryRelay(
            PostCallAnalysisDeliveryRepository repository,
            WebhookToolInvoker webhookToolInvoker,
            PostCallAnalysisDeliveryProperties properties
    ) {
        this.repository = repository;
        this.webhookToolInvoker = webhookToolInvoker;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${agent.post-call.delivery.fixed-delay}")
    @Transactional
    public void deliverPendingResults() {
        List<PostCallAnalysisDelivery> deliveries = repository.lockBatchByStatus(
                PostCallAnalysisDeliveryStatus.PENDING,
                PageRequest.of(0, properties.getBatchSize())
        );
        for (PostCallAnalysisDelivery delivery : deliveries) {
            attempt(delivery);
        }
    }

    private void attempt(PostCallAnalysisDelivery delivery) {
        try {
            WebhookToolResult result = webhookToolInvoker.invoke(
                    delivery.getWebhookUrl(), delivery.getPayloadJson(), properties.getDeliveryTimeout());
            if (result.successful()) {
                delivery.markDelivered();
                repository.save(delivery);
                log.info("Post-call analysis delivered deliveryId={} resultId={}",
                        delivery.getDeliveryId(), delivery.getResultId());
            } else {
                fail(delivery, "Webhook returned status " + result.statusCode());
            }
        } catch (WebhookInvocationException exception) {
            fail(delivery, exception.getMessage());
        }
    }

    private void fail(PostCallAnalysisDelivery delivery, String reason) {
        delivery.markFailed(reason, properties.getMaxAttempts());
        repository.save(delivery);
        log.warn(
                "Post-call analysis delivery failed deliveryId={} resultId={} attempts={} status={}",
                delivery.getDeliveryId(), delivery.getResultId(), delivery.getAttempts(), delivery.getStatus()
        );
    }
}
