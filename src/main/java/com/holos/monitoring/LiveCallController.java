package com.holos.monitoring;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The read path live call monitoring's checklist line asked for — read-only, entirely additive:
 * nothing here mutates a call's state. Every route carries {@code {tenantId}}, so entitlement is
 * enforced centrally by {@code TenantContextInterceptor} before this method runs, the same
 * convention {@code QaController}/{@code PostCallAnalysisController} already follow for their own
 * tenant-scoped reads.
 *
 * <p>This is a polling read, not a push/streaming one — named as a real, deliberate scope
 * boundary, not an oversight. No SSE or WebSocket-to-browser infrastructure exists anywhere in this
 * codebase today (the one existing WebSocket endpoint, {@code /media-stream}, is a caller-facing
 * audio/text transport, architecturally the wrong shape to repurpose for a supervisor watching a
 * call). A client polls this endpoint for the current state, the same shape
 * {@code DashboardController} already uses for the rest of the operator-facing read surface — true
 * push is real, separate future work.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/calls")
public class LiveCallController {

    private final LiveCallMonitoringService monitoringService;

    public LiveCallController(LiveCallMonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/{sessionId}/live")
    public LiveCallView liveCall(@PathVariable String tenantId, @PathVariable String sessionId) {
        return monitoringService.requireLiveCall(tenantId, sessionId);
    }
}
