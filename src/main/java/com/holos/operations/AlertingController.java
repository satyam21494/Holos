package com.holos.operations;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/alerting")
public class AlertingController {
    private final AlertingService service;
    public AlertingController(AlertingService service) { this.service = service; }
    public record RuleRequest(String name, AlertMetric metric, double threshold, AlertSeverity severity, List<String> notificationChannels, Boolean enabled) {}
    @GetMapping("/rules") public List<AlertRule> rules(@PathVariable String tenantId) { return service.rules(tenantId); }
    @PostMapping("/rules") @ResponseStatus(HttpStatus.CREATED) public AlertRule create(@PathVariable String tenantId, @RequestBody RuleRequest request) { return service.create(tenantId, request.name(), request.metric(), request.threshold(), request.severity(), request.notificationChannels()); }
    @PutMapping("/rules/{ruleId}") public AlertRule update(@PathVariable String tenantId, @PathVariable String ruleId, @RequestBody RuleRequest request) { return service.update(tenantId, ruleId, request.name(), request.metric(), request.threshold(), request.severity(), request.enabled() == null || request.enabled(), request.notificationChannels()); }
    @GetMapping("/events") public List<AlertEvent> events(@PathVariable String tenantId) { return service.events(tenantId); }
    @GetMapping("/notifications") public List<AlertNotification> notifications(@PathVariable String tenantId) { return service.notifications(tenantId); }
    @PostMapping("/evaluate") public List<AlertEvent> evaluate(@PathVariable String tenantId, @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to) { Instant end = to == null ? Instant.now() : to; return service.evaluate(tenantId, from == null ? end.minusSeconds(86_400) : from, end); }
    @PostMapping("/events/{eventId}/acknowledge") public AlertEvent acknowledge(@PathVariable String tenantId, @PathVariable String eventId, @RequestParam(defaultValue = "operator") String actor) { return service.acknowledge(tenantId, eventId, actor); }
    @PostMapping("/events/{eventId}/resolve") public AlertEvent resolve(@PathVariable String tenantId, @PathVariable String eventId, @RequestParam(defaultValue = "operator") String actor) { return service.resolve(tenantId, eventId, actor); }
    @PostMapping("/events/{eventId}/assign") public AlertEvent assign(@PathVariable String tenantId, @PathVariable String eventId, @RequestParam(defaultValue = "operator") String actor) { return service.assign(tenantId, eventId, actor); }
}
