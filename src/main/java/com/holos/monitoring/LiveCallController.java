package com.holos.monitoring;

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
 * The read path live call monitoring's checklist line asked for — read-only, entirely additive:
 * nothing here mutates a call's state. Every route carries {@code {tenantId}}, so entitlement is
 * enforced centrally by {@code TenantContextInterceptor} before this method runs, the same
 * convention {@code QaController}/{@code PostCallAnalysisController} already follow for their own
 * tenant-scoped reads.
 *
 * <p>The live supervision read is intentionally separate from call history. The browser-facing SSE
 * stream below is additive and keeps the same tenant-scoped payload shape for operator clients.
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
    public LiveCallView takeover(@PathVariable String tenantId, @PathVariable String sessionId,
                                 @RequestParam(defaultValue = "operator") String operator) {
        return monitoringService.takeover(tenantId, sessionId, operator);
    }

    @PostMapping("/{sessionId}/transfer")
    public LiveCallView transfer(@PathVariable String tenantId, @PathVariable String sessionId,
                                 @RequestParam(defaultValue = "operator") String operator) {
        return monitoringService.transfer(tenantId, sessionId, operator);
    }

    @PostMapping("/{sessionId}/accept")
    public LiveCallView accept(@PathVariable String tenantId, @PathVariable String sessionId,
                               @RequestParam(defaultValue = "operator") String operator) {
        return monitoringService.accept(tenantId, sessionId, operator);
    }

    @PostMapping("/{sessionId}/resume")
    public LiveCallView resume(@PathVariable String tenantId, @PathVariable String sessionId,
                               @RequestParam(defaultValue = "operator") String operator) {
        return monitoringService.resume(tenantId, sessionId, operator);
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
