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

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        Instant now = Instant.now();
        List<CallSessionSnapshot> active = bankingVoiceAgentService.activeSessionSnapshots();
        List<CallSessionSnapshot> completed = bankingVoiceAgentService.completedSessionSnapshots();
        List<CallDashboardRow> callRows = Stream.concat(
                        active.stream().map(session -> CallDashboardRow.from(session, "ACTIVE", now)),
                        completed.stream().map(session -> CallDashboardRow.from(session, "COMPLETED", now))
                )
                .sorted(Comparator.comparing(CallDashboardRow::startedAt).reversed())
                .limit(MAX_CALL_ROWS)
                .toList();

        List<CardBlockDashboardRow> blockedCards = cardBlockRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .limit(MAX_BLOCKED_CARD_ROWS)
                .map(CardBlockDashboardRow::from)
                .toList();

        List<AuditLogRow> auditLogs = outboxEventRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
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
                cardBlockRepository.count(),
                averageHandlingTimeSeconds,
                intentCounts(active, completed),
                callRows,
                blockedCards,
                auditLogs
        );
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
