package com.holos.knowledgebase;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The REST surface Stage 3 shipped without: everything in {@code com.holos.knowledgebase} — create,
 * ingest (TEXT and URL, the two source types actually implemented), search, and scheduled re-sync —
 * previously reachable only from a direct service call, not from outside this codebase.
 *
 * <p>Follows {@link com.holos.agent.AgentController}'s exact conventions: {@code /api/v1/tenants/
 * {tenantId}/...}, tenant entitlement enforced centrally by {@code TenantContextInterceptor} before
 * any method here runs, {@code @Valid @RequestBody} request records, {@code 201 Created} on genuine
 * resource creation. Ingest is deliberately not {@code 201}: {@link KnowledgeBaseService#syncChunks}
 * (what both ingest endpoints funnel through) diffs against whatever is already stored, so calling it
 * again is a re-sync, not a second creation of the same resource — {@code 200} with the resulting
 * chunk set is the honest response for what actually happened.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/knowledge-bases")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeBaseIngestService ingestService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService, KnowledgeBaseIngestService ingestService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.ingestService = ingestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeBaseResponse createKnowledgeBase(
            @PathVariable String tenantId, @Valid @RequestBody KnowledgeBaseCreateRequest request
    ) {
        KnowledgeBase knowledgeBase =
                knowledgeBaseService.createKnowledgeBase(tenantId, request.name(), request.sourceType());
        return KnowledgeBaseResponse.from(knowledgeBase);
    }

    @GetMapping
    public List<KnowledgeBaseResponse> knowledgeBases(@PathVariable String tenantId) {
        return knowledgeBaseService.listKnowledgeBases(tenantId).stream()
                .map(KnowledgeBaseResponse::from)
                .toList();
    }

    @GetMapping("/{knowledgeBaseId}")
    public KnowledgeBaseResponse knowledgeBase(@PathVariable String tenantId, @PathVariable String knowledgeBaseId) {
        return KnowledgeBaseResponse.from(knowledgeBaseService.getKnowledgeBase(tenantId, knowledgeBaseId));
    }

    @PostMapping("/{knowledgeBaseId}/ingest/text")
    public List<KnowledgeBaseChunkResponse> ingestText(
            @PathVariable String tenantId,
            @PathVariable String knowledgeBaseId,
            @Valid @RequestBody IngestTextRequest request
    ) {
        return ingestService.ingestText(tenantId, knowledgeBaseId, request.text(), request.sourceRef()).stream()
                .map(KnowledgeBaseChunkResponse::from)
                .toList();
    }

    @PostMapping("/{knowledgeBaseId}/ingest/url")
    public List<KnowledgeBaseChunkResponse> ingestUrl(
            @PathVariable String tenantId,
            @PathVariable String knowledgeBaseId,
            @Valid @RequestBody IngestUrlRequest request
    ) {
        return ingestService.ingestUrl(tenantId, knowledgeBaseId, request.url()).stream()
                .map(KnowledgeBaseChunkResponse::from)
                .toList();
    }

    @GetMapping("/{knowledgeBaseId}/search")
    public List<KnowledgeBaseSearchResultResponse> search(
            @PathVariable String tenantId,
            @PathVariable String knowledgeBaseId,
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK
    ) {
        return knowledgeBaseService.search(tenantId, knowledgeBaseId, query, topK).stream()
                .map(KnowledgeBaseSearchResultResponse::from)
                .toList();
    }

    @PostMapping("/{knowledgeBaseId}/sync-schedule")
    public KnowledgeBaseResponse enableScheduledSync(
            @PathVariable String tenantId,
            @PathVariable String knowledgeBaseId,
            @Valid @RequestBody EnableScheduledSyncRequest request
    ) {
        knowledgeBaseService.enableScheduledSync(tenantId, knowledgeBaseId, request.cronSchedule());
        return KnowledgeBaseResponse.from(knowledgeBaseService.getKnowledgeBase(tenantId, knowledgeBaseId));
    }
}
