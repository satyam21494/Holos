package com.holos.observability;

import com.holos.config.AgentProperties;
import com.holos.domain.CallIntent;
import com.holos.domain.EscalationReason;
import com.holos.events.OutboxEventRepository;
import com.holos.events.OutboxEventStatus;
import com.holos.status.SystemIncidentRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class OperationalMetrics {

    private final MeterRegistry registry;
    private final AgentProperties properties;
    // Backs bank_voice_agent_synthetic_check_last_success_epoch_seconds -- one gauge per channel,
    // registered lazily on that channel's first success (see recordSyntheticCheckResult) rather
    // than eagerly for all three, so a channel that has never once succeeded (still on `mock`, or
    // genuinely broken since day one) reports no time series at all instead of a misleading "0"
    // that a naive `time() - 0` alert expression would read as "epoch, i.e. infinitely stale."
    private final ConcurrentHashMap<String, AtomicLong> syntheticCheckLastSuccessEpochSeconds = new ConcurrentHashMap<>();

    public OperationalMetrics(
            MeterRegistry registry,
            OutboxEventRepository outboxEventRepository,
            SystemIncidentRepository systemIncidentRepository,
            AgentProperties properties
    ) {
        this.properties = properties;
        this.registry = registry;
        Gauge.builder(
                        "bank_voice_agent_kafka_outbox_backlog",
                        outboxEventRepository,
                        repository -> repository.countByStatus(OutboxEventStatus.PENDING)
                )
                .description("Pending transactional outbox events waiting for Kafka publication.")
                .register(registry);
        // D7: a CERT-In-reportable incident (Annexure I) past its 6-hour deadline with no report
        // filed yet -- a real legal-deadline breach, not just an operational nuisance, so the
        // matching alert rule (infra/observability/alerts.yml) fires with for: 0m.
        Gauge.builder(
                        "bank_voice_agent_cert_in_incidents_overdue",
                        systemIncidentRepository,
                        repository -> repository.countByCertInReportableTrueAndCertInReportedAtIsNullAndCertInDeadlineBefore(Instant.now())
                )
                .description("CERT-In-reportable incidents past their 6-hour reporting deadline with no report filed yet.")
                .register(registry);
    }

    /** Label value for tenant-scoped metrics; "aggregate" when the label is disabled. */
    private String tenantTag(String tenantId) {
        if (!properties.getObservability().isTenantMetricLabel()) {
            return "aggregate";
        }
        return tenantId == null || tenantId.isBlank() ? "unknown" : tenantId;
    }

    public void recordIntent(CallIntent intent, double confidence) {
        recordIntent(null, intent, confidence);
    }

    public void recordIntent(String tenantId, CallIntent intent, double confidence) {
        Counter.builder("bank_voice_agent_intent_count")
                .description("Detected customer intent count.")
                .tag("tenant", tenantTag(tenantId))
                .tag("intent", tag(intent))
                .register(registry)
                .increment();
        DistributionSummary.builder("bank_voice_agent_ai_confidence")
                .description("AI or rules-based intent confidence score.")
                .baseUnit("ratio")
                .tag("tenant", tenantTag(tenantId))
                .tag("intent", tag(intent))
                .publishPercentileHistogram()
                .register(registry)
                .record(confidence);
    }

    public void recordEscalation(EscalationReason reason) {
        recordEscalation(null, reason);
    }

    public void recordEscalation(String tenantId, EscalationReason reason) {
        Counter.builder("bank_voice_agent_escalations_total")
                .description("Human handoff/escalation count.")
                .tag("tenant", tenantTag(tenantId))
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
        recordHandlingTime(null, startedAt, endedAt, intent, escalated);
    }

    public void recordHandlingTime(
            String tenantId,
            Instant startedAt,
            Instant endedAt,
            CallIntent intent,
            boolean escalated
    ) {
        if (startedAt == null || endedAt == null || endedAt.isBefore(startedAt)) {
            return;
        }
        Timer.builder("bank_voice_agent_average_handling_time")
                .description("Completed call handling duration.")
                .tag("tenant", tenantTag(tenantId))
                .tag("intent", tag(intent))
                .tag("escalated", Boolean.toString(escalated))
                .publishPercentileHistogram()
                .register(registry)
                .record(Duration.between(startedAt, endedAt));
    }

    public void recordCardBlock(boolean successful) {
        recordCardBlock(null, successful);
    }

    public void recordCardBlock(String tenantId, boolean successful) {
        Counter.builder("bank_voice_agent_card_block_total")
                .description("Card block workflow outcomes.")
                .tag("tenant", tenantTag(tenantId))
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

    /** {@link com.holos.billing.BillingDunningService} calls this on every real payment failure it
     * escalates -- an alert rule on this counter's rate is the "notice a payment-pipeline anomaly
     * before support tickets pile up" half of billing operability. */
    public void recordBillingPaymentFailure(String tenantId, String provider) {
        Counter.builder("bank_voice_agent_billing_payment_failure_total")
                .description("Real payment failures recorded against a tenant's billing account.")
                .tag("tenant", tenantTag(tenantId))
                .tag("provider", safe(provider))
                .register(registry)
                .increment();
    }

    /** {@link com.holos.billing.BillingRefundService} calls this on every refund attempt,
     * succeeded or not -- a spike in {@code outcome=failed} is a real signal (a misconfigured
     * gateway, a payment id that no longer exists on Razorpay's side) worth alerting on. */
    public void recordBillingRefund(String tenantId, String outcome) {
        Counter.builder("bank_voice_agent_billing_refund_total")
                .description("Refund attempts against a tenant's billing account, by outcome.")
                .tag("tenant", tenantTag(tenantId))
                .tag("outcome", safe(outcome))
                .register(registry)
                .increment();
    }

    public void recordRateLimitRejected(String scope) {
        Counter.builder("bank_voice_agent_rate_limit_rejected_total")
                .description("Requests rejected by an in-process rate limit.")
                .tag("scope", safe(scope))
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

    /**
     * Which delegate actually served a session on the shadow-run path, and separately, whether that
     * session's candidate later reported an error — the two numbers a shadow-run exists to produce:
     * how many sessions ran on the candidate, and how many of those had a problem.
     */
    public void recordShadowRunSelection(String tenantId, String selectedProvider) {
        Counter.builder("bank_voice_agent_shadow_run_selection_total")
                .description("Which realtime provider a shadow-run session was routed to.")
                .tag("tenant", tenantTag(tenantId))
                .tag("provider", safe(selectedProvider))
                .register(registry)
                .increment();
    }

    public void recordShadowRunCandidateError(String tenantId) {
        Counter.builder("bank_voice_agent_shadow_run_candidate_errors_total")
                .description("Error events reported by the shadow-run candidate provider.")
                .tag("tenant", tenantTag(tenantId))
                .register(registry)
                .increment();
    }

    /**
     * {@link com.holos.synthetic.SyntheticTransactionCheckJob} calls this after every real SMS,
     * WhatsApp, or CRM synthetic check it attempts (A6 in {@code docs/production-launch-roadmap.md}
     * -- unit tests against fake servers structurally cannot catch a live vendor-side change, so
     * this is what actually would). Two independent signals, deliberately: a plain success/failure
     * counter for "did the last attempt fail," and a per-channel last-success gauge for "has this
     * channel succeeded recently at all" -- the second is what an alert rule should key on
     * ({@code time() - this_gauge > threshold}), since a job that silently stopped running
     * altogether (a bad deploy, a scheduler wedged) produces zero failures on the counter too and
     * would otherwise go unnoticed.
     */
    public void recordSyntheticCheckResult(String channel, boolean success) {
        String channelTag = safe(channel);
        Counter.builder("bank_voice_agent_synthetic_check_total")
                .description("Synthetic (canary) provider transaction checks, by channel and outcome.")
                .tag("channel", channelTag)
                .tag("outcome", success ? "success" : "failure")
                .register(registry)
                .increment();
        if (!success) {
            return;
        }
        syntheticCheckLastSuccessEpochSeconds
                .computeIfAbsent(channelTag, key -> {
                    AtomicLong value = new AtomicLong();
                    Gauge.builder(
                                    "bank_voice_agent_synthetic_check_last_success_epoch_seconds",
                                    value,
                                    AtomicLong::get
                            )
                            .description("Epoch seconds of the last successful synthetic provider check, by channel.")
                            .tag("channel", key)
                            .register(registry);
                    return value;
                })
                .set(Instant.now().getEpochSecond());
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
