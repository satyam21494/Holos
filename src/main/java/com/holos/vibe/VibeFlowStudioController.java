package com.holos.vibe;

import com.holos.security.AuthenticatedActor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Review-first API for prompt-to-flow authoring inside Agent Builder.
 *
 * <p>{@code requestedBy}/{@code appliedBy}/{@code rejectedBy} are resolved from the caller's real
 * {@link Authentication} via {@link AuthenticatedActor}, not trusted as plain request fields — see
 * the H6 finding in {@code docs/post-pr60-production-readiness-review.md}. Status itself
 * (VALIDATED/APPLIED/REJECTED) was never client-forgeable — this closes the remaining gap, which
 * was the audit trail for exactly the human-review gate this feature's safety story depends on.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations")
public class VibeFlowStudioController {

    private final VibeFlowStudioService studio;

    public VibeFlowStudioController(VibeFlowStudioService studio) {
        this.studio = studio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VibeFlowGenerationResponse generate(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @Valid @RequestBody VibeFlowGenerateRequest request,
            Authentication authentication
    ) {
        VibeFlowGenerateRequest resolved = new VibeFlowGenerateRequest(
                request.objective(), request.context(), request.baseVersionId(), request.toolBindings(),
                AuthenticatedActor.resolve(authentication, request.requestedBy()));
        return studio.generate(tenantId, agentId, resolved);
    }

    @GetMapping
    public List<VibeFlowGenerationResponse> list(@PathVariable String tenantId, @PathVariable String agentId) {
        return studio.list(tenantId, agentId);
    }

    @GetMapping("/{generationId}")
    public VibeFlowGenerationResponse get(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String generationId
    ) {
        return studio.get(tenantId, agentId, generationId);
    }

    @PostMapping("/{generationId}/apply")
    public VibeFlowApplyResponse apply(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String generationId,
            @Valid @RequestBody VibeFlowApplyRequest request,
            Authentication authentication
    ) {
        VibeFlowApplyRequest resolved = new VibeFlowApplyRequest(
                AuthenticatedActor.resolve(authentication, request.appliedBy()));
        return studio.apply(tenantId, agentId, generationId, resolved);
    }

    @PostMapping("/{generationId}/reject")
    public VibeFlowGenerationResponse reject(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String generationId,
            @Valid @RequestBody VibeFlowRejectRequest request,
            Authentication authentication
    ) {
        VibeFlowRejectRequest resolved = new VibeFlowRejectRequest(
                AuthenticatedActor.resolve(authentication, request.rejectedBy()), request.reason());
        return studio.reject(tenantId, agentId, generationId, resolved);
    }
}
