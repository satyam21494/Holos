package com.holos.monitoring;

import com.holos.security.AuthenticatedActor;
import com.holos.security.rbac.TenantAdminAuthorization;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The read endpoints below are read-only and additive: entitlement is enforced centrally by
 * {@code TenantContextInterceptor} before either method runs, the same convention
 * {@code QaController}/{@code PostCallAnalysisController} already follow for their own tenant-scoped
 * reads. The live supervision read is intentionally separate from call history. The browser-facing
 * SSE stream is additive and keeps the same tenant-scoped payload shape for operator clients.
 *
 * <p>{@code takeover}/{@code transfer}/{@code accept}/{@code resume} are a different matter — each
 * mutates a live call's state (see {@link LiveCallMonitoringService}) and is gated with
 * {@link TenantAdminAuthorization}, the same bar every other privileged tenant action in this
 * codebase applies (see that class's own javadoc). Tenant *ownership* of the session itself was
 * already correctly enforced in {@code LiveCallMonitoringService#session} before this fix; the gap
 * being closed here is that any authenticated member of the tenant — not just an admin/operator —
 * could call these four regardless of role.
 *
 * <p>{@code operator} on all four is likewise resolved from the caller's real
 * {@link Authentication} via {@link AuthenticatedActor} rather than trusted as a plain request
 * parameter (H5) — the query parameter now only matters when security is disabled.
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

    @GetMapping("/live")
    public java.util.List<LiveCallView> liveCalls(@PathVariable String tenantId) {
        return monitoringService.liveCalls(tenantId);
    }

    @PostMapping("/{sessionId}/takeover")
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public LiveCallView takeover(@PathVariable String tenantId, @PathVariable String sessionId,
                                 @RequestParam(defaultValue = "operator") String operator,
                                 Authentication authentication) {
        return monitoringService.takeover(tenantId, sessionId, AuthenticatedActor.resolve(authentication, operator));
    }

    @PostMapping("/{sessionId}/transfer")
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public LiveCallView transfer(@PathVariable String tenantId, @PathVariable String sessionId,
                                 @RequestParam(defaultValue = "operator") String operator,
                                 Authentication authentication) {
        return monitoringService.transfer(tenantId, sessionId, AuthenticatedActor.resolve(authentication, operator));
    }

    @PostMapping("/{sessionId}/accept")
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public LiveCallView accept(@PathVariable String tenantId, @PathVariable String sessionId,
                               @RequestParam(defaultValue = "operator") String operator,
                               Authentication authentication) {
        return monitoringService.accept(tenantId, sessionId, AuthenticatedActor.resolve(authentication, operator));
    }

    @PostMapping("/{sessionId}/resume")
    @PreAuthorize(TenantAdminAuthorization.EXPRESSION)
    public LiveCallView resume(@PathVariable String tenantId, @PathVariable String sessionId,
                               @RequestParam(defaultValue = "operator") String operator,
                               Authentication authentication) {
        return monitoringService.resume(tenantId, sessionId, AuthenticatedActor.resolve(authentication, operator));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable String tenantId) {
        SseEmitter emitter = new SseEmitter(0L);
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "holos-live-call-stream");
            thread.setDaemon(true);
            return thread;
        });
        Runnable send = () -> {
            try {
                emitter.send(SseEmitter.event().name("live-calls").data(monitoringService.liveCalls(tenantId)));
            } catch (IOException | IllegalStateException exception) {
                emitter.complete();
                executor.shutdownNow();
            }
        };
        send.run();
        executor.scheduleAtFixedRate(send, 2, 2, TimeUnit.SECONDS);
        emitter.onCompletion(executor::shutdownNow);
        emitter.onTimeout(() -> { executor.shutdownNow(); emitter.complete(); });
        emitter.onError(error -> executor.shutdownNow());
        return emitter;
    }
}
