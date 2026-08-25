package com.holos.vibe;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Review-first API for prompt-to-flow authoring inside Agent Builder. */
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
            @Valid @RequestBody VibeFlowGenerateRequest request
    ) {
        return studio.generate(tenantId, agentId, request);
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
            @Valid @RequestBody VibeFlowApplyRequest request
    ) {
        return studio.apply(tenantId, agentId, generationId, request);
    }

    @PostMapping("/{generationId}/reject")
    public VibeFlowGenerationResponse reject(
            @PathVariable String tenantId,
            @PathVariable String agentId,
            @PathVariable String generationId,
            @Valid @RequestBody VibeFlowRejectRequest request
    ) {
        return studio.reject(tenantId, agentId, generationId, request);
    }
}
