package com.bankvoiceagent.dashboard;

import com.bankvoiceagent.card.CardBlockRepository;
import com.bankvoiceagent.domain.CallSessionSnapshot;
import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.service.BankingVoiceAgentService;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final int MAX_CALL_ROWS = 30;
    private static final int MAX_BLOCKED_CARD_ROWS = 20;
    private static final int MAX_AUDIT_ROWS = 40;

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final CardBlockRepository cardBlockRepository;
    private final OutboxEventRepository outboxEventRepository;

    public DashboardService(
            BankingVoiceAgentService bankingVoiceAgentService,
            CardBlockRepository cardBlockRepository,
            OutboxEventRepository outboxEventRepository
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.cardBlockRepository = cardBlockRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    /**
     * Platform-wide operations view spanning every tenant. Reachable only through
     * {@code /api/v1/admin/**}, which is restricted to platform operations roles. Tenant users must
     * use {@link #summaryFor(String)} instead.
     */
    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        return build(null);
    }

    /**
     * Tenant-scoped operations view. Every row is filtered to the supplied tenant; the caller's
     * entitlement to that tenant is enforced upstream by the tenant context interceptor.
     */
    @Transactional(readOnly = true)
    public DashboardSummary summaryFor(String tenantId) {
        return build(tenantId);
    }

    private DashboardSummary build(String tenantId) {
        Instant now = Instant.now();
        List<CallSessionSnapshot> active = filterByTenant(bankingVoiceAgentService.activeSessionSnapshots(), tenantId);
        List<CallSessionSnapshot> completed = filterByTenant(bankingVoiceAgentService.completedSessionSnapshots(), tenantId);
        List<CallDashboardRow> callRows = Stream.concat(
                        active.stream().map(session -> CallDashboardRow.from(session, "ACTIVE", now)),
                        completed.stream().map(session -> CallDashboardRow.from(session, "COMPLETED", now))
                )
                .sorted(Comparator.comparing(CallDashboardRow::startedAt).reversed())
                .limit(MAX_CALL_ROWS)
                .toList();

        List<CardBlockDashboardRow> blockedCards = (tenantId == null
                ? cardBlockRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                : cardBlockRepository.findByTenantIdOrderByCreatedAtDesc(
                        tenantId, PageRequest.of(0, MAX_BLOCKED_CARD_ROWS)))
                .stream()
                .limit(MAX_BLOCKED_CARD_ROWS)
                .map(CardBlockDashboardRow::from)
                .toList();

        List<AuditLogRow> auditLogs = (tenantId == null
                ? outboxEventRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                : outboxEventRepository.findByTenantIdOrderByCreatedAtDesc(
                        tenantId, PageRequest.of(0, MAX_AUDIT_ROWS)))
                .stream()
                .limit(MAX_AUDIT_ROWS)
                .map(AuditLogRow::from)
                .toList();

        long escalations = Stream.concat(active.stream(), completed.stream())
                .filter(CallSessionSnapshot::escalationRequired)
                .count();

        double averageHandlingTimeSeconds = completed.stream()
                .mapToLong(session -> session.handlingTimeSeconds(now))
                .average()
                .orElseGet(() -> active.stream()
                        .mapToLong(session -> session.handlingTimeSeconds(now))
                        .average()
                        .orElse(0.0));

        return new DashboardSummary(
                now,
                active.size(),
                completed.size(),
                active.size() + completed.size(),
                escalations,
                tenantId == null ? cardBlockRepository.count() : cardBlockRepository.countByTenantId(tenantId),
                averageHandlingTimeSeconds,
                intentCounts(active, completed),
                callRows,
                blockedCards,
                auditLogs
        );
    }

    private List<CallSessionSnapshot> filterByTenant(List<CallSessionSnapshot> sessions, String tenantId) {
        if (tenantId == null) {
            return sessions;
        }
        return sessions.stream()
                .filter(session -> tenantId.equals(session.tenantId()))
                .toList();
    }

    private Map<String, Long> intentCounts(List<CallSessionSnapshot> active, List<CallSessionSnapshot> completed) {
        return Stream.concat(active.stream(), completed.stream())
                .collect(Collectors.groupingBy(
                        session -> session.currentIntent().name(),
                        TreeMap::new,
                        Collectors.counting()
                ));
    }
}
