package com.holos.agent;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The in-editor test call the graph editor was missing entirely: run a {@code CONVERSATION_FLOW}
 * version — DRAFT included — as a text conversation, no phone number or carrier required. See
 * {@link FlowTestSessionService}'s javadoc for why this is a separate, unpersisted session type
 * rather than a reuse of the real-call path.
 *
 * <p>Two resources, not nested under {@code /agents/{agentId}/versions/{versionId}} throughout:
 * creation needs the agent/version to validate ownership and type, but a turn only ever needs the
 * test session id — carrying the longer path on every turn would be pure noise for the caller.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}")
public class FlowTestSessionController {

    private final FlowTestSessionService flowTestSessionService;

    public FlowTestSessionController(FlowTestSessionService flowTestSessionService) {
        this.flowTestSessionService = flowTestSessionService;
    }

    @PostMapping("/agents/{agentId}/versions/{versionId}/test-sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public FlowTestSessionResponse start(
            @PathVariable String tenantId, @PathVariable String agentId, @PathVariable String versionId
    ) {
        String testSessionId = flowTestSessionService.start(tenantId, agentId, versionId);
        return new FlowTestSessionResponse(testSessionId);
    }

    @PostMapping("/test-sessions/{testSessionId}/turns")
    public FlowTestTurnResponse turn(
            @PathVariable String tenantId,
            @PathVariable String testSessionId,
            @Valid @RequestBody FlowTestTurnRequest request
    ) {
        FlowTestSessionService.TracedTurn turn =
                flowTestSessionService.turnWithTrace(tenantId, testSessionId, request.text());
        return FlowTestTurnResponse.from(turn.result(), turn.trace());
    }

    /** Every turn this test session has run, with a per-node roll-up. */
    @GetMapping("/test-sessions/{testSessionId}/trace")
    public FlowTestTraceResponse trace(@PathVariable String tenantId, @PathVariable String testSessionId) {
        return flowTestSessionService.trace(tenantId, testSessionId);
    }

    @DeleteMapping("/test-sessions/{testSessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void end(@PathVariable String tenantId, @PathVariable String testSessionId) {
        flowTestSessionService.end(tenantId, testSessionId);
    }
}
