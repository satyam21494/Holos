package com.holos.operations;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertingService {
    private final AlertRuleRepository rules; private final AlertEventRepository events; private final AlertNotificationRepository notifications;
    private final OperationsAnalyticsService analytics; private final ObjectMapper mapper;
    public AlertingService(AlertRuleRepository rules, AlertEventRepository events, AlertNotificationRepository notifications, OperationsAnalyticsService analytics, ObjectMapper mapper) { this.rules = rules; this.events = events; this.notifications = notifications; this.analytics = analytics; this.mapper = mapper; }
    public List<AlertRule> rules(String tenantId) { return rules.findByTenantIdOrderByCreatedAtDesc(tenantId); }
    public List<AlertEvent> events(String tenantId) { return events.findByTenantIdOrderByLastSeenAtDesc(tenantId); }
    public List<AlertNotification> notifications(String tenantId) { return notifications.findByTenantIdOrderByIdDesc(tenantId); }
    public AlertRule create(String tenantId, String name, AlertMetric metric, double threshold, AlertSeverity severity, List<String> channels) { return rules.save(new AlertRule(tenantId, name, metric, threshold, severity, json(channels))); }
    public AlertRule update(String tenantId, String ruleId, String name, AlertMetric metric, double threshold, AlertSeverity severity, boolean enabled, List<String> channels) { AlertRule rule = rule(tenantId, ruleId); rule.update(name, metric, threshold, severity, enabled, json(channels)); return rules.save(rule); }
    @Transactional
    public List<AlertEvent> evaluate(String tenantId, Instant from, Instant to) {
        var summary = analytics.summarize(tenantId, from, to, null, null, 0);
        return rules(tenantId).stream().filter(AlertRule::isEnabled).map(rule -> {
            double value = switch (rule.getMetric()) {
                case ESCALATION_RATE -> summary.calls() == 0 ? 0 : (summary.escalations() * 100.0 / summary.calls());
                case AHT_SECONDS -> summary.averageHandleTimeSeconds(); case QA_SCORE -> summary.qaAverage(); case CALL_VOLUME -> summary.calls(); case PII_REDACTION_FAILURES -> 0;
            };
            boolean breached = rule.getMetric() == AlertMetric.QA_SCORE ? value < rule.getThreshold() : value >= rule.getThreshold();
            if (!breached) return null;
            AlertEvent event = events.findByTenantIdAndIncidentKeyAndStatusNot(tenantId, rule.getRuleId() + ":" + rule.getMetric(), AlertStatus.RESOLVED).orElse(null);
            if (event == null) event = events.save(new AlertEvent(tenantId, rule, value, rule.getName() + " breached at " + value)); else { event.touch(value); event = events.save(event); }
            if (event.getFirstSeenAt().equals(event.getLastSeenAt())) notifyChannels(tenantId, event, rule.getNotificationChannelsJson());
            return event;
        }).filter(java.util.Objects::nonNull).toList();
    }
    public AlertEvent acknowledge(String tenantId, String eventId, String actor) { AlertEvent event = event(tenantId, eventId); event.acknowledge(actor); return events.save(event); }
    public AlertEvent resolve(String tenantId, String eventId, String actor) { AlertEvent event = event(tenantId, eventId); event.resolve(actor); return events.save(event); }
    public AlertEvent assign(String tenantId, String eventId, String actor) { AlertEvent event = event(tenantId, eventId); event.assign(actor); return events.save(event); }
    private AlertRule rule(String tenantId, String id) { return rules.findByTenantIdAndRuleId(tenantId, id).orElseThrow(() -> new EntityNotFoundException("Unknown alert rule: " + id)); }
    private AlertEvent event(String tenantId, String id) { return events.findByTenantIdAndEventId(tenantId, id).orElseThrow(() -> new EntityNotFoundException("Unknown alert event: " + id)); }
    private void notifyChannels(String tenantId, AlertEvent event, String channelsJson) { try { for (String channel : mapper.readValue(channelsJson, new TypeReference<List<String>>() {})) notifications.save(new AlertNotification(event.getEventId(), tenantId, channel)); } catch (Exception ignored) { notifications.save(new AlertNotification(event.getEventId(), tenantId, "internal")); } }
    private String json(List<String> channels) { try { return mapper.writeValueAsString(channels == null ? List.of("internal") : channels); } catch (Exception exception) { throw new IllegalArgumentException("Invalid notification channels", exception); } }
}
