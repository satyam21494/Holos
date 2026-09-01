package com.holos.dashboard;

import com.holos.card.CardBlockRepository;
import com.holos.card.CardBlockResponse;
import com.holos.card.CardBlockStatus;
import com.holos.card.CardBlockWorkflowService;
import com.holos.domain.CallIntent;
import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import com.holos.events.OutboxEventStatus;
import com.holos.security.AuthenticatedActor;
import com.holos.sessions.CallSessionRecord;
import com.holos.sessions.CallSessionRepository;
import com.holos.sessions.CallSessionStatus;
import jakarta.persistence.EntityNotFoundException;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The platform-admin-dashboard capabilities {@code DashboardController}'s single fixed-size
 * summary couldn't cover: search/pagination over calls, audit logs, and sensitive-workflow cases
 * that each have far more rows than the 20-40 the summary endpoint caps at; a reversal action for
 * a sensitive-workflow case; a cross-tenant leaderboard; and outbox-queue health that reflects
 * actual staleness, not a hardcoded badge. Everything here is under {@code /api/v1/admin/**},
 * already restricted to {@code ADMIN}/{@code OPERATOR}/{@code AUDITOR} by {@code SecurityConfig}.
 */
@RestController
public class AdminOpsController {

    private static final int MAX_PAGE_SIZE = 200;

    private final CallSessionRepository callSessionRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final CardBlockRepository cardBlockRepository;
    private final CardBlockWorkflowService cardBlockWorkflowService;
    private final AdminActionAuditService adminActionAuditService;

    public AdminOpsController(
            CallSessionRepository callSessionRepository,
            OutboxEventRepository outboxEventRepository,
            CardBlockRepository cardBlockRepository,
            CardBlockWorkflowService cardBlockWorkflowService,
            AdminActionAuditService adminActionAuditService
    ) {
        this.callSessionRepository = callSessionRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.cardBlockRepository = cardBlockRepository;
        this.cardBlockWorkflowService = cardBlockWorkflowService;
        this.adminActionAuditService = adminActionAuditService;
    }

    /** Cross-tenant call search -- every filter optional; omitting {@code tenantId} is exactly
     * what makes this "cross-tenant" rather than the tenant-scoped dashboard's own call list. */
    @GetMapping("/api/v1/admin/calls/search")
    public PageResponse<CallDashboardRow> searchCalls(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) CallIntent intent,
            @RequestParam(required = false) CallSessionStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Instant now = Instant.now();
        Page<CallSessionRecord> result = callSessionRepository.search(
                blankToNull(tenantId), intent, status, likeParam(query), pageable(page, size, "startedAt"));
        return PageResponse.from(result.map(record -> CallDashboardRow.from(
                record.toSnapshot(), record.getStatus().name(), now)));
    }

    /** Cross-tenant audit-log search -- same optional-filter shape as {@link #searchCalls}. */
    @GetMapping("/api/v1/admin/audit-logs/search")
    public PageResponse<AuditLogRow> searchAuditLogs(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<OutboxEvent> result = outboxEventRepository.search(
                blankToNull(tenantId), blankToNull(type), likeParam(query), pageable(page, size, "createdAt"));
        return PageResponse.from(result.map(AuditLogRow::from));
    }

    /** Cross-tenant sensitive-workflow-case search, with real pagination -- the dashboard summary
     * caps this section at 20 rows regardless of how many actually exist. */
    @GetMapping("/api/v1/admin/card-blocks/search")
    public PageResponse<CardBlockDashboardRow> searchCardBlocks(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) CardBlockStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<com.holos.card.CardBlockCase> result = cardBlockRepository.search(
                blankToNull(tenantId), status, pageable(page, size, "createdAt"));
        return PageResponse.from(result.map(CardBlockDashboardRow::from));
    }

    /** The reversal action itself -- see {@code CardBlockWorkflowService.unblockCard}'s own
     * javadoc for why it never existed before. */
    @PostMapping("/api/v1/admin/card-blocks/{caseId}/unblock")
    public CardBlockResponse unblockCard(@PathVariable String caseId, Authentication authentication) {
        String actor = AuthenticatedActor.resolve(authentication, "operator");
        try {
            CardBlockResponse response = cardBlockWorkflowService.unblockCard(caseId, actor);
            adminActionAuditService.record(actor, "UNBLOCK_CARD", "CardBlockCase", caseId, null);
            return response;
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    /** Per-tenant volume and escalation-rate ranking -- nothing on the dashboard today lets staff
     * spot an outlier tenant without paging through every tenant's own numbers by hand. */
    @GetMapping("/api/v1/admin/tenants/leaderboard")
    public List<TenantLeaderboardRow> tenantLeaderboard() {
        Map<String, Long> blockedCardsByTenant = cardBlockRepository.findAll().stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        com.holos.card.CardBlockCase::getTenantId, java.util.stream.Collectors.counting()));
        return callSessionRepository.tenantLeaderboard().stream()
                .map(summary -> new TenantLeaderboardRow(
                        summary.getTenantId(),
                        summary.getTotalCalls(),
                        summary.getEscalations(),
                        summary.getTotalCalls() == 0 ? 0.0
                                : Math.round((summary.getEscalations() * 1000.0) / summary.getTotalCalls()) / 10.0,
                        blockedCardsByTenant.getOrDefault(summary.getTenantId(), 0L)
                ))
                .sorted(Comparator.comparingLong(TenantLeaderboardRow::totalCalls).reversed())
                .toList();
    }

    /** Real staleness, not a hardcoded "HEALTHY" badge -- confirmed live before this endpoint
     * existed that every outbox event in a fresh demo-seed run sits at {@code PENDING}
     * indefinitely with no relay consumer running locally; {@code staleAfter} defaults to 5
     * minutes, a real relay poll interval order of magnitude, not an arbitrary round number. */
    @GetMapping("/api/v1/admin/outbox/health")
    public OutboxHealth outboxHealth(@RequestParam(defaultValue = "PT5M") Duration staleAfter) {
        long pending = outboxEventRepository.countByStatus(OutboxEventStatus.PENDING);
        long failed = outboxEventRepository.countByStatus(OutboxEventStatus.FAILED);
        Instant oldestPendingAt = outboxEventRepository
                .findFirstByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING)
                .map(OutboxEvent::getCreatedAt)
                .orElse(null);
        long oldestPendingAgeSeconds = oldestPendingAt == null
                ? 0 : Duration.between(oldestPendingAt, Instant.now()).getSeconds();
        boolean healthy = failed == 0 && oldestPendingAgeSeconds <= staleAfter.getSeconds();
        return new OutboxHealth(healthy, pending, failed, oldestPendingAgeSeconds, oldestPendingAt);
    }

    /** Who did what, from the dashboard -- see {@link AdminActionLog}'s own javadoc for scope. */
    @GetMapping("/api/v1/admin/actions")
    public PageResponse<AdminActionLog> recentAdminActions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return PageResponse.from(adminActionAuditService.recent(pageable(page, size, "occurredAt")));
    }

    private static Pageable pageable(int page, int size, String sortField) {
        int boundedSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        return PageRequest.of(Math.max(0, page), boundedSize, Sort.by(Sort.Direction.DESC, sortField));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /** JPQL {@code like} needs the wildcards and a case-normalized value baked into the bind
     * parameter itself -- {@code like :query} with a bare value only ever matches an exact string. */
    private static String likeParam(String query) {
        String trimmed = blankToNull(query);
        return trimmed == null ? null : "%" + trimmed.toLowerCase(Locale.ROOT) + "%";
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        static <T> PageResponse<T> from(Page<T> page) {
            return new PageResponse<>(
                    page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public record TenantLeaderboardRow(
            String tenantId, long totalCalls, long escalations, double escalationRatePercent, long blockedCardCases) {
    }

    public record OutboxHealth(
            boolean healthy, long pending, long failed, long oldestPendingAgeSeconds, Instant oldestPendingAt) {
    }
}
