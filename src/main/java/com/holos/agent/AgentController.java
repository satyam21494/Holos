package com.holos.agent;

import com.holos.security.AuthenticatedActor;
import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stage 5's builder API: the read/write path for {@link AgentDefinition}/{@link AgentVersion} the
 * graph editor scaffold (Stage 5's first slice) was built ahead of and explicitly labeled as not
 * yet wired to. "Write" almost always means "author a new version" — a version is immutable once
 * promoted past {@code DRAFT} (see {@link AgentVersion}'s own javadoc) — with exactly one
 * deliberate exception: {@link #updateDraft} overwrites a {@code DRAFT}'s own content in place,
 * which is what makes autosave possible without minting a new version number on every debounced
 * save. Nothing past {@code DRAFT} is ever editable through this controller.
 *
 * <p>Every route carries {@code {tenantId}}; entitlement is enforced centrally by
 * {@code TenantContextInterceptor} before any method here runs, the same convention every other
 * tenant-scoped route in this codebase already follows. Unlike the read-only controllers Stage 4
 * built (post-call analysis, AI QA), this one genuinely writes, so it follows
 * {@code TenantPlatformController}'s shape instead — {@code @Valid @RequestBody} request records,
 * {@code 201 Created} on creation — since that is the one existing controller in this codebase that
 * already does real authoring writes over HTTP.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/agents")
public class AgentController {

    private final AgentVersionService agentVersionService;
    private final AgentVersionReviewService reviewService;

    public AgentController(AgentVersionService agentVersionService, AgentVersionReviewService reviewService) {
        this.agentVersionService = agentVersionService;
        this.reviewService = reviewService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgentDefinitionResponse createAgent(
            @PathVariable String tenantId, @Valid @RequestBody AgentDefinitionCreateRequest request
    ) {
        AgentDefinition agent = agentVersionService.createAgent(tenantId, request.name(), request.industry());
        return AgentDefinitionResponse.from(agent);
    }

    @GetMapping
    public List<AgentDefinitionResponse> agents(@PathVariable String tenantId) {
        return agentVersionService.listAgents(tenantId).stream()
                .map(AgentDefinitionResponse::from)
                .toList();
    }

    @GetMapping("/{agentId}")
    public AgentDefinitionResponse agent(@PathVariable String tenantId, @PathVariable String agentId) {
        return AgentDefinitionResponse.from(agentVersionService.requireAgent(tenantId, agentId));
    }

    @GetMapping("/{agentId}/versions")
    public List<AgentVersionResponse> versions(@PathVariable String tenantId, @PathVariable String agentId) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        return agentVersionService.listVersions(agent).stream()
                .map(version -> response(version))
                .toList();
    }

    @GetMapping("/{agentId}/versions/{versionId}")
    public AgentVersionResponse version(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String versionId
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        return response(version);
    }

    /**
     * Always creates a new draft — see the class javadoc for why there is no edit-in-place
     * endpoint. Exactly one of {@code promptText}/{@code graph} is required, matching
     * {@code request.agentType()}; the graph, if present, is validated by
     * {@link FlowGraphValidator} inside {@link AgentVersionService#createConversationFlowVersion}
     * before anything is written — a malformed graph never reaches the database, and the caller
     * gets back exactly why (see {@code ApiExceptionHandler.handleFlowGraphValidation}).
     */
    @PostMapping("/{agentId}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    public AgentVersionResponse createVersion(
            @PathVariable String tenantId, @PathVariable String agentId, @Valid @RequestBody AgentVersionCreateRequest request
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVoiceConfig voiceConfig = request.voiceConfig();
        AgentBehaviorConfig behaviorConfig = request.behaviorConfig();
        AgentVersion version = switch (request.agentType()) {
            case CONVERSATION_FLOW -> {
                if (request.graph() == null) {
                    throw new IllegalArgumentException("graph is required for a CONVERSATION_FLOW version.");
                }
                yield agentVersionService.createConversationFlowVersion(
                        agent, request.graph(), voiceConfig, behaviorConfig, request.dynamicVariables(), request.toolBindings());
            }
            case SINGLE_PROMPT -> {
                if (request.promptText() == null || request.promptText().isBlank()) {
                    throw new IllegalArgumentException("promptText is required for a SINGLE_PROMPT version.");
                }
                yield agentVersionService.createSinglePromptVersion(
                        agent, request.promptText(), voiceConfig, behaviorConfig, request.dynamicVariables(), request.toolBindings());
            }
        };
        return response(version);
    }

    /**
     * The one genuine in-place edit in this controller — overwrites a DRAFT's content rather than
     * minting a new version, which is what makes autosave possible without flooding the version
     * list. Refused for anything past DRAFT by {@link AgentVersionService#updateDraft} itself
     * (409-shaped {@code IllegalArgumentException} — see {@code ApiExceptionHandler}), not
     * re-checked here.
     */
    @PutMapping("/{agentId}/versions/{versionId}")
    public AgentVersionResponse updateDraft(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String versionId,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody AgentVersionUpdateRequest request
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        AgentVersion updated = agentVersionService.updateDraft(
                version, request.promptText(), request.graph(), request.voiceConfig(),
                request.behaviorConfig(), request.dynamicVariables(), request.toolBindings(),
                parseRevision(ifMatch));
        return response(updated);
    }

    /** {@code If-Match} carries the revision the client loaded, bare or quoted ({@code 3} or {@code "3"}).
     * Absent means the client does not track revisions and the save is unchecked, as before. */
    private static Long parseRevision(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(ifMatch.strip().replace("\"", ""));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("If-Match must be the numeric revision of the version you loaded.");
        }
    }

    /** Server-recorded reviews of a version and whether the production gate is currently satisfied. */
    @GetMapping("/{agentId}/versions/{versionId}/reviews")
    public AgentVersionReviewDtos.ReviewStatusResponse reviews(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String versionId,
            Authentication authentication
    ) {
        AgentVersion version = agentVersionService.requireVersion(agentVersionService.requireAgent(tenantId, agentId), versionId);
        return AgentVersionReviewDtos.ReviewStatusResponse.from(
                reviewService.status(version, AuthenticatedActor.resolve(authentication, null)));
    }

    /** Writes a review attributed to the authenticated caller. */
    @PostMapping("/{agentId}/versions/{versionId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public AgentVersionReviewDtos.ReviewStatusResponse review(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String versionId,
            @RequestBody AgentVersionReviewDtos.ReviewRequest request, Authentication authentication
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        String reviewer = AuthenticatedActor.resolve(authentication, null);
        reviewService.submit(agent, version, reviewer, request.decision(), request.note());
        return AgentVersionReviewDtos.ReviewStatusResponse.from(reviewService.status(version, reviewer));
    }

    /**
     * Restores a version that previously served as PRODUCTION and retires what is live now. Same
     * tenant-admin policy as publishing: it changes which content real callers reach.
     */
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    @PostMapping("/{agentId}/versions/{versionId}/rollback")
    public AgentVersionReviewDtos.RollbackResponse rollback(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String versionId,
            @RequestBody AgentVersionReviewDtos.RollbackRequest request, Authentication authentication
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersionService.RollbackResult result = agentVersionService.rollback(
                agent, versionId, AuthenticatedActor.resolve(authentication, null), request.reason());
        return new AgentVersionReviewDtos.RollbackResponse(
                response(result.restored()), result.retired().stream().map(AgentVersion::getVersionId).toList());
    }

    /** Release events (promotions, rollbacks) newest first, plus the versions a rollback may restore. */
    @GetMapping("/{agentId}/release-history")
    public AgentVersionReviewDtos.ReleaseHistoryResponse releaseHistory(
            @PathVariable String tenantId, @PathVariable String agentId
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        java.util.Map<String, Integer> numbers = new java.util.HashMap<>();
        agentVersionService.listVersions(agent).forEach(version -> numbers.put(version.getVersionId(), version.getVersionNumber()));
        List<AgentVersionReviewDtos.EventResponse> events = agentVersionService.releaseHistory(agent, 100).stream()
                .map(event -> new AgentVersionReviewDtos.EventResponse(
                        event.getVersionId(), numbers.get(event.getVersionId()), event.getEventType(),
                        event.getFromStatus(), event.getToStatus(), event.getActor(), event.getNote(), event.getCreatedAt()))
                .toList();
        List<AgentVersionReviewDtos.RollbackTarget> targets = agentVersionService.rollbackTargets(agent).stream()
                .map(version -> new AgentVersionReviewDtos.RollbackTarget(
                        version.getVersionId(), version.getVersionNumber(), version.getPromotedAt()))
                .toList();
        return new AgentVersionReviewDtos.ReleaseHistoryResponse(events, targets);
    }

    /**
     * {@code AGENT_DESIGNER} may promote a version up to {@code STAGING} -- that is its job. Only
     * {@code TENANT_ADMIN}-or-higher may promote to {@code PRODUCTION}: that is the point an agent
     * starts talking to real customers, a materially higher-stakes action than drafting or
     * validating one, and the one place in this controller where the RBAC line between "authoring
     * an agent" and "administering the tenant" actually falls. Everything else in this controller
     * stays open to {@code AGENT_DESIGNER}, unchanged from before this slice.
     *
     * <p>{@code promotedBy}/{@code publishedBy} below are resolved from the caller's real
     * {@link Authentication} via {@link AuthenticatedActor}, not trusted as a plain request field —
     * see the H6 finding in {@code docs/post-pr60-production-readiness-review.md}: the audit trail
     * for exactly the action this RBAC split exists to protect was previously whatever name the
     * caller felt like sending.
     */
    @PreAuthorize("#request.target().name() != 'PRODUCTION' or " + TenantAdminAuthorization.EXPRESSION)
    @PostMapping("/{agentId}/versions/{versionId}/promote")
    public AgentVersionResponse promote(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String versionId,
            @Valid @RequestBody AgentVersionPromoteRequest request,
            Authentication authentication
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        AgentVersion promoted = agentVersionService.promote(
                version, request.target(), AuthenticatedActor.resolve(authentication, request.promotedBy()));
        return response(promoted);
    }

    /** Publish is an explicit alias for the production promotion step so the UI and audit language
     * match the operator's mental model. The same tenant-admin policy protects both routes. */
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    @PostMapping("/{agentId}/versions/{versionId}/publish")
    public AgentVersionResponse publish(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String versionId,
            @Valid @RequestBody AgentVersionPublishRequest request,
            Authentication authentication
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        return response(agentVersionService.publish(
                version, AuthenticatedActor.resolve(authentication, request.publishedBy())));
    }

    private FlowGraph graphOrNull(AgentVersion version) {
        return version.getAgentType() == AgentType.CONVERSATION_FLOW ? agentVersionService.readGraph(version) : null;
    }

    private AgentVersionResponse response(AgentVersion version) {
        return AgentVersionResponse.from(
                version,
                graphOrNull(version),
                agentVersionService.readDynamicVariables(version),
                agentVersionService.readToolBindings(version)
        );
    }
}
