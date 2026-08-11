package com.bankvoiceagent.observability;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.EscalationReason;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.events.OutboxEventStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class OperationalMetrics {

    private final MeterRegistry registry;

    public OperationalMetrics(MeterRegistry registry, OutboxEventRepository outboxEventRepository) {
        this.registry = registry;
        Gauge.builder(
                        "bank_voice_agent_kafka_outbox_backlog",
                        outboxEventRepository,
                        repository -> repository.countByStatus(OutboxEventStatus.PENDING)
                )
                .description("Pending transactional outbox events waiting for Kafka publication.")
                .register(registry);
    }

    public void recordIntent(CallIntent intent, double confidence) {
        Counter.builder("bank_voice_agent_intent_count")
                .description("Detected customer intent count.")
                .tag("intent", tag(intent))
                .register(registry)
                .increment();
        DistributionSummary.builder("bank_voice_agent_ai_confidence")
                .description("AI or rules-based intent confidence score.")
                .baseUnit("ratio")
                .tag("intent", tag(intent))
                .publishPercentileHistogram()
                .register(registry)
                .record(confidence);
    }

    public void recordEscalation(EscalationReason reason) {
        Counter.builder("bank_voice_agent_escalations_total")
                .description("Human handoff/escalation count.")
                .tag("reason", tag(reason))
                .register(registry)
                .increment();
    }

    public void recordVerificationFailure(String method, String reason) {
        Counter.builder("bank_voice_agent_verification_failures_total")
                .description("Customer verification failure count.")
                .tag("method", safe(method))
                .tag("reason", safe(reason))
                .register(registry)
                .increment();
    }

    public void recordHandlingTime(Instant startedAt, Instant endedAt, CallIntent intent, boolean escalated) {
        if (startedAt == null || endedAt == null || endedAt.isBefore(startedAt)) {
            return;
        }
        Timer.builder("bank_voice_agent_average_handling_time")
                .description("Completed call handling duration.")
                .tag("intent", tag(intent))
                .tag("escalated", Boolean.toString(escalated))
                .publishPercentileHistogram()
                .register(registry)
                .record(Duration.between(startedAt, endedAt));
    }

    public void recordCardBlock(boolean successful) {
        Counter.builder("bank_voice_agent_card_block_total")
                .description("Card block workflow outcomes.")
                .tag("outcome", successful ? "success" : "failure")
                .register(registry)
                .increment();
    }

    public void recordWebhookSignatureFailure(String provider) {
        Counter.builder("bank_voice_agent_webhook_signature_failures_total")
                .description("Rejected provider webhooks due to invalid signature or shared secret.")
                .tag("provider", safe(provider))
                .register(registry)
                .increment();
    }

    public void recordAiProvider(Duration latency, String outcome) {
        Timer.builder("bank_voice_agent_ai_provider_latency")
                .description("AI provider request or realtime operation latency.")
                .tag("outcome", safe(outcome))
                .publishPercentileHistogram()
                .register(registry)
                .record(latency == null ? Duration.ZERO : latency);
        if (!"success".equalsIgnoreCase(outcome)) {
            Counter.builder("bank_voice_agent_ai_provider_failures_total")
                    .description("AI provider operation failures.")
                    .tag("outcome", safe(outcome))
                    .register(registry)
                    .increment();
        }
    }

    private String tag(Enum<?> value) {
        return value == null ? "unknown" : value.name().toLowerCase(Locale.ROOT);
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.replaceAll("[^A-Za-z0-9_.-]", "_").toLowerCase(Locale.ROOT);
    }
}
