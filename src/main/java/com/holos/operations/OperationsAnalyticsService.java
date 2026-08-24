package com.holos.operations;

import com.holos.metering.UsageComponentTotal;
import com.holos.metering.UsageLedgerQueryService;
import com.holos.campaign.CampaignTargetRepository;
import com.holos.qa.QaResult;
import com.holos.qa.QaResultRepository;
import com.holos.sessions.CallSessionRecord;
import com.holos.sessions.CallSessionRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class OperationsAnalyticsService {
    private final CallSessionRepository calls;
    private final CampaignTargetRepository campaignTargets;
    private final QaResultRepository qa;
    private final UsageLedgerQueryService usage;

    public OperationsAnalyticsService(CallSessionRepository calls, CampaignTargetRepository campaignTargets, QaResultRepository qa, UsageLedgerQueryService usage) {
        this.calls = calls; this.campaignTargets = campaignTargets; this.qa = qa; this.usage = usage;
    }

    public AnalyticsSnapshot summarize(String tenantId, Instant from, Instant to, String agentId, String campaignId, double costPerMinute) {
        Set<String> campaignCallIds = campaignCallIds(campaignId);
        List<CallSessionRecord> records = calls.findByTenantIdAndStartedAtBetweenOrderByStartedAtAsc(tenantId, from, to).stream()
                .filter(record -> agentId == null || agentId.isBlank() || agentId.equals(record.getAgentVersionId()))
                .filter(record -> campaignCallIds == null || campaignCallIds.contains(record.getSessionId())).toList();
        long total = records.size();
        long escalated = records.stream().filter(CallSessionRecord::isEscalationRequired).count();
        long completed = records.stream().filter(record -> record.getStatus().name().equals("COMPLETED")).count();
        long seconds = records.stream().map(CallSessionRecord::toSnapshot).mapToLong(snapshot -> Duration.between(snapshot.startedAt(), snapshot.endedAt() == null ? Instant.now() : snapshot.endedAt()).toSeconds()).sum();
        Map<String, Long> failures = records.stream().filter(CallSessionRecord::isEscalationRequired).map(record -> record.toSnapshot().currentIntent().name()).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        List<QaResult> scored = qa.findByTenantIdOrderByEvaluatedAtDesc(tenantId).stream().filter(result -> !result.getEvaluatedAt().isBefore(from) && !result.getEvaluatedAt().isAfter(to) && result.getOverallScore() != null).toList();
        double qaAverage = scored.stream().mapToDouble(result -> result.getOverallScore().doubleValue()).average().orElse(0);
        List<UsageComponentTotal> usageTotals = usage.breakdownForPeriod(tenantId, from, to);
        BigDecimal minutes = usageTotals.stream().filter(item -> "min".equalsIgnoreCase(item.unit())).map(UsageComponentTotal::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        double estimatedCost = minutes.doubleValue() * Math.max(0, costPerMinute);
        return new AnalyticsSnapshot(from, to, campaignId, total, completed, escalated, total == 0 ? 0 : (double) (total - escalated) / total, total == 0 ? 0 : (double) seconds / total, estimatedCost, qaAverage, failures, usageTotals);
    }

    private Set<String> campaignCallIds(String campaignId) {
        if (campaignId == null || campaignId.isBlank()) {
            return null;
        }
        try {
            return campaignTargets.findByCampaignId(Long.parseLong(campaignId)).stream()
                    .map(target -> target.getCallSid())
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
        } catch (NumberFormatException ignored) {
            return Set.of();
        }
    }

    public record AnalyticsSnapshot(Instant from, Instant to, String campaignId, long calls, long completed, long escalations,
                                     double containmentRate, double averageHandleTimeSeconds, double estimatedCost,
                                     double qaAverage, Map<String, Long> failureIntents, List<UsageComponentTotal> usage) {}
}
