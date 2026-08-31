package com.holos.billing;

import com.holos.metering.UsageComponent;
import com.holos.metering.UsageLedgerEntry;
import com.holos.metering.UsageLedgerRepository;
import com.holos.omnichannel.ConversationMessageRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingLimitService {

    private final TenantBillingAccountRepository accountRepository;
    private final UsageLedgerRepository usageRepository;
    private final ConversationMessageRepository messageRepository;
    private final BillingOverageRepository overageRepository;
    private final BillingReliabilityRepository reliabilityRepository;
    private final BillingQuotaSnapshotRepository snapshotRepository;

    public BillingLimitService(
            TenantBillingAccountRepository accountRepository,
            UsageLedgerRepository usageRepository,
            ConversationMessageRepository messageRepository,
            BillingOverageRepository overageRepository,
            BillingReliabilityRepository reliabilityRepository,
            BillingQuotaSnapshotRepository snapshotRepository
    ) {
        this.accountRepository = accountRepository;
        this.usageRepository = usageRepository;
        this.messageRepository = messageRepository;
        this.overageRepository = overageRepository;
        this.reliabilityRepository = reliabilityRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional
    public BillingLimitsResponse evaluate(String tenantId, Instant at) {
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("No billing account for tenant: " + tenantId));
        Instant periodStart = at.atZone(ZoneOffset.UTC).with(TemporalAdjusters.firstDayOfMonth())
                .toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant periodEnd = periodStart.atZone(ZoneOffset.UTC).plusMonths(1).toInstant();
        List<UsageLedgerEntry> entries = usageRepository.findByTenantIdAndOccurredAtBetween(tenantId, periodStart, at);
        Map<BillingLimitMetric, BigDecimal> used = new EnumMap<>(BillingLimitMetric.class);
        used.put(BillingLimitMetric.VOICE_MINUTES, entries.stream().filter(this::isVoiceMinutes)
                .map(UsageLedgerEntry::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));
        used.put(BillingLimitMetric.MESSAGES, BigDecimal.valueOf(messageRepository.countByTenantIdAndOccurredAtBetween(tenantId, periodStart, at)));
        used.put(BillingLimitMetric.TOOL_CALLS, entries.stream().filter(this::isToolCall)
                .map(UsageLedgerEntry::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));

        BillingReliability reliability = reliabilityRepository.findByTenantId(tenantId)
                .orElseGet(() -> reliabilityRepository.save(new BillingReliability(tenantId)));
        List<BillingQuotaResponse> quotas = new ArrayList<>();
        for (BillingLimitMetric metric : BillingLimitMetric.values()) {
            BigDecimal quantity = used.get(metric);
            BigDecimal quota = BillingPlanPolicy.quota(account.getPlan(), metric);
            BigDecimal overage = quantity.subtract(quota).max(BigDecimal.ZERO);
            boolean allowed = reliability.getState() != BillingReliabilityState.SUSPENDED
                    && reliability.getState() != BillingReliabilityState.READ_ONLY
                    && overage.signum() == 0;
            quotas.add(new BillingQuotaResponse(metric, quantity, quota, quota.subtract(quantity).max(BigDecimal.ZERO), overage, allowed));
            if (overage.signum() > 0) {
                overageRepository.findByTenantIdAndPeriodStartAndMetricAndStatus(
                                tenantId, periodStart, metric, BillingOverageStatus.OPEN)
                        .orElseGet(() -> {
                            long rate = BillingPlanPolicy.overageRatePaisePerUnit(account.getPlan(), metric);
                            long amountPaise = overage.multiply(BigDecimal.valueOf(rate))
                                    .setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
                            return overageRepository.save(new BillingOverage(
                                    tenantId, periodStart, periodEnd, metric, quantity, quota, amountPaise));
                        });
            }
        }
        BillingQuotaSnapshot snapshot = snapshotRepository.findByTenantIdAndPeriodStart(tenantId, periodStart)
                .orElseGet(() -> new BillingQuotaSnapshot(tenantId, periodStart, periodEnd));
        snapshot.update(used.get(BillingLimitMetric.VOICE_MINUTES), used.get(BillingLimitMetric.MESSAGES), used.get(BillingLimitMetric.TOOL_CALLS));
        snapshotRepository.save(snapshot);
        return new BillingLimitsResponse(account.getPlan(), periodStart, periodEnd, reliability.getState(), quotas);
    }

    @Transactional(readOnly = true)
    public BillingReliability reliability(String tenantId) {
        return reliabilityRepository.findByTenantId(tenantId).orElseGet(() -> new BillingReliability(tenantId));
    }

    @Transactional
    public BillingReliability updateReliability(String tenantId, BillingReliabilityRequest request) {
        BillingReliability reliability = reliabilityRepository.findByTenantId(tenantId)
                .orElseGet(() -> new BillingReliability(tenantId));
        reliability.update(request.state(), request.reason(), request.retryAfter());
        return reliabilityRepository.save(reliability);
    }

    @Transactional
    public BillingQuotaResponse check(String tenantId, BillingLimitMetric metric, BigDecimal quantity) {
        BillingLimitsResponse limits = evaluate(tenantId, Instant.now());
        BillingQuotaResponse current = limits.quotas().stream()
                .filter(quota -> quota.metric() == metric).findFirst().orElseThrow();
        BigDecimal projected = current.used().add(quantity);
        BigDecimal overage = projected.subtract(current.quota()).max(BigDecimal.ZERO);
        return new BillingQuotaResponse(metric, projected, current.quota(),
                current.quota().subtract(projected).max(BigDecimal.ZERO), overage,
                current.allowed() && overage.signum() == 0);
    }

    @Transactional(readOnly = true)
    public List<BillingOverage> overages(String tenantId) {
        return overageRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    @Transactional
    public BillingOverage acknowledgeOverage(String tenantId, Long id) {
        BillingOverage overage = overageRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Overage not found: " + id));
        overage.acknowledge();
        return overage;
    }

    @Transactional
    public BillingOverage waiveOverage(String tenantId, Long id) {
        BillingOverage overage = overageRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Overage not found: " + id));
        overage.waive();
        return overage;
    }

    private boolean isVoiceMinutes(UsageLedgerEntry entry) {
        return "min".equalsIgnoreCase(entry.getUnit()) && switch (entry.getComponent()) {
            case VOICE_INFRA, TELEPHONY -> true;
            default -> false;
        };
    }

    private boolean isToolCall(UsageLedgerEntry entry) {
        return entry.getComponent() == UsageComponent.ADDON
                && ("tool".equalsIgnoreCase(entry.getUnit()) || "call".equalsIgnoreCase(entry.getUnit()));
    }
}
