package com.holos.operations;

import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/analytics")
public class AnalyticsController {
    private final OperationsAnalyticsService analytics;
    public AnalyticsController(OperationsAnalyticsService analytics) { this.analytics = analytics; }
    @GetMapping("/summary")
    public OperationsAnalyticsService.AnalyticsSnapshot summary(@PathVariable String tenantId, @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to, @RequestParam(required = false) String agentId, @RequestParam(required = false) String campaignId, @RequestParam(defaultValue = "0") double costPerMinute) {
        Instant end = to == null ? Instant.now() : to; Instant start = from == null ? end.minusSeconds(86_400) : from;
        return analytics.summarize(tenantId, start, end, agentId, campaignId, costPerMinute);
    }
    @GetMapping("/failure-intents")
    public Map<String, Long> failureIntents(@PathVariable String tenantId, @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to) {
        Instant end = to == null ? Instant.now() : to; Instant start = from == null ? end.minusSeconds(86_400) : from;
        return analytics.summarize(tenantId, start, end, null, null, 0).failureIntents();
    }
    @GetMapping("/timeseries")
    public OperationsAnalyticsService.AnalyticsSnapshot timeseries(@PathVariable String tenantId, @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to, @RequestParam(required = false) String agentId, @RequestParam(required = false) String campaignId) {
        Instant end = to == null ? Instant.now() : to; Instant start = from == null ? end.minusSeconds(86_400) : from;
        return analytics.summarize(tenantId, start, end, agentId, campaignId, 0);
    }
}
