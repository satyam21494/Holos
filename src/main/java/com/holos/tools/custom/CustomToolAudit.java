package com.holos.tools.custom;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CustomToolAudit {
    private final EventPublisher events;
    public CustomToolAudit(EventPublisher events) { this.events = events; }

    public static String actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        String name = authentication == null ? "runtime" : authentication.getName();
        return name.substring(0, Math.min(name.length(), 200));
    }

    public void record(String tenant, String type, String id, Map<String, String> metadata) {
        var payload = new LinkedHashMap<>(metadata);
        payload.put("actor", actor());
        events.publish(DomainEvent.forTenant(type, id, tenant, payload));
    }
}
