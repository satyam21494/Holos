package com.holos.sessions;

import com.holos.metering.UsageLedgerQueryService;
import com.holos.domain.CallIntent;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Stage 5's call list and cost-per-call breakdown — read-only, entirely additive to
 * {@code DurableCallSessionPersistence} (the sole writer of {@code call_sessions}) and
 * {@code UsageRecorder} (the sole writer of {@code usage_ledger}). Every route carries
 * {@code {tenantId}}; entitlement is enforced centrally by {@code TenantContextInterceptor} before
 * any method here runs, the same convention every other tenant-scoped route in this codebase
 * follows.
 *
 * <p>Deliberately reads {@code call_sessions} in Postgres, not ClickHouse, despite the plan doc's
 * own "reads ClickHouse call_summary" phrasing — see {@link CallHistoryService}'s javadoc for why
 * that premise didn't hold once checked against what {@code call_summary_mv} actually contains.
 *
 * <p>{@code /usage}, not {@code /cost}: see {@code UsageLedgerQueryService} for why this reports
 * real recorded quantities per {@code UsageComponent} rather than a currency figure no pricing data
 * in this codebase could honestly produce.
 *
 * <p>{@code /transcript} reads the already-redacted transcript {@code CallTranscriptEntryRepository}
 * already exists to serve — {@link CallHistoryService#transcriptForCall} is what actually enforces
 * tenant ownership, since {@code call_transcript_entries} carries no {@code tenantId} column itself.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/calls")
public class CallHistoryController {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 200;

    private final CallHistoryService callHistoryService;
    private final UsageLedgerQueryService usageLedgerQueryService;

    public CallHistoryController(CallHistoryService callHistoryService, UsageLedgerQueryService usageLedgerQueryService) {
        this.callHistoryService = callHistoryService;
        this.usageLedgerQueryService = usageLedgerQueryService;
    }

    /**
     * {@code status} narrows to {@code ACTIVE}/{@code COMPLETED}; omitted, every call the tenant
     * has, newest first. Genuinely paginated (see {@link CallSessionRepository}'s own javadoc) —
     * {@code call_sessions} has no retention/purge job and grows without bound.
     */
    @GetMapping
    public CallListPageResponse calls(
            @PathVariable String tenantId,
            @RequestParam(required = false) CallSessionStatus status,
            @RequestParam(required = false) CallIntent intent,
            @RequestParam(required = false) String agentVersionId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        var pageable = PageRequest.of(Math.max(page, 0), boundedSize, Sort.by("startedAt").descending());
        return CallListPageResponse.from(callHistoryService.search(tenantId, status, intent, agentVersionId, from, to, query, pageable));
    }

    /** Exports the same server-side query used by the paged list, never just the current browser page. */
    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(
            @PathVariable String tenantId,
            @RequestParam(required = false) CallSessionStatus status,
            @RequestParam(required = false) CallIntent intent,
            @RequestParam(required = false) String agentVersionId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String query
    ) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintWriter writer = new PrintWriter(bytes, true, StandardCharsets.UTF_8)) {
            writer.println("session_id,caller,intent,status,agent_version,started_at,ended_at,duration_seconds,escalated,confidence,last_tool");
            for (CallSessionRecord record : callHistoryService.searchAll(tenantId, status, intent, agentVersionId, from, to, query)) {
                CallListRowResponse row = CallListRowResponse.from(record);
                writer.printf("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
                        csv(row.sessionId()), csv(row.callerPhoneNumber()), csv(row.currentIntent()), csv(row.status()),
                        csv(row.agentVersionId()), csv(row.startedAt()), csv(row.endedAt()), csv(row.durationSeconds()),
                        row.escalationRequired(), row.confidence(), csv(row.lastToolName()));
            }
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=holos-calls-" + tenantId + ".csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes.toByteArray());
    }

    private static String csv(Object value) {
        String raw = value == null ? "" : String.valueOf(value);
        return '"' + raw.replace("\"", "\"\"") + '"';
    }

    @GetMapping("/{sessionId}")
    public CallListRowResponse call(@PathVariable String tenantId, @PathVariable String sessionId) {
        return CallListRowResponse.from(callHistoryService.requireCall(tenantId, sessionId));
    }

    @GetMapping("/{sessionId}/usage")
    public UsageBreakdownResponse usage(@PathVariable String tenantId, @PathVariable String sessionId) {
        // Confirms the call exists and belongs to this tenant before returning anything — the same
        // 404-on-unowned-or-unknown discipline every other tenant-scoped read already applies, so a
        // usage_ledger row can never be reached through a call id belonging to another tenant.
        callHistoryService.requireCall(tenantId, sessionId);
        return UsageBreakdownResponse.from(
                tenantId, sessionId, usageLedgerQueryService.breakdownForCall(tenantId, sessionId));
    }

    @GetMapping("/{sessionId}/transcript")
    public TranscriptResponse transcript(@PathVariable String tenantId, @PathVariable String sessionId) {
        return TranscriptResponse.from(
                tenantId, sessionId, callHistoryService.transcriptForCall(tenantId, sessionId));
    }
}
