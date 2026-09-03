package com.holos.integrationsconsole;

import com.holos.provider.calendar.CalendarConnectionRepository;
import com.holos.provider.crm.CrmConnectionRepository;
import com.holos.provider.datasource.DataSourceConnectionRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Service
public class IntegrationConnections {
    private final CrmConnectionRepository crm;
    private final CalendarConnectionRepository calendar;
    private final DataSourceConnectionRepository data;
    private final Environment environment;
    private final IntegrationStore store;

    public IntegrationConnections(CrmConnectionRepository crm, CalendarConnectionRepository calendar,
                                  DataSourceConnectionRepository data, Environment environment, IntegrationStore store) {
        this.crm = crm; this.calendar = calendar; this.data = data; this.environment = environment; this.store = store;
    }

    // Internal only. Never serialize this record: it contains provider credentials.
    record SecretConnection(String key, long id, String provider, String category, String name,
                            boolean enabled, Instant createdAt, String token, String secondary, String domain) { }

    List<SecretConnection> all(String tenant) {
        List<SecretConnection> result = new ArrayList<>();
        crm.findByTenantId(tenant).ifPresent(c -> result.add(new SecretConnection("crm", c.getId(), c.getProvider().name(),
                "CRM", c.getProvider().name(), c.isEnabled(), c.getCreatedAt(), c.getAccessToken(), c.getSecondaryCredential(), c.getApiDomain())));
        calendar.findByTenantId(tenant).ifPresent(c -> result.add(new SecretConnection("calendar", c.getId(), c.getProvider().name(),
                "CALENDAR", c.getProvider().name(), c.isEnabled(), c.getCreatedAt(), c.getAccessToken(), c.getSecondaryCredential(), c.getApiDomain())));
        data.findAllByTenantIdOrderByNameAsc(tenant).forEach(c -> result.add(new SecretConnection("datasource:" + c.getName(), c.getId(),
                c.getProvider().name(), "DATASOURCE", c.getName(), c.isEnabled(), c.getCreatedAt(), c.getAccessToken(), c.getSecondaryCredential(), c.getApiDomain())));
        return result;
    }

    SecretConnection require(String tenant, String key) {
        return all(tenant).stream().filter(c -> c.key().equals(key)).findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Integration connection not found"));
    }

    String mode(String category) {
        return "tenant-routed".equals(environment.getProperty("agent.provider." + category.toLowerCase(), "mock"))
                ? "LIVE" : "MOCK";
    }

    public List<Connection> list(String tenant) { return all(tenant).stream().map(c -> response(tenant, c)).toList(); }

    Connection response(String tenant, SecretConnection c) {
        var state = store.state(tenant, c.key());
        if (!state.isEmpty() && ((Number) state.get("connection_id")).longValue() != c.id()) state = java.util.Map.of();
        Instant expiry = IntegrationStore.instant(state.get("expires_at"));
        String status = expiry == null ? "EXPIRY_UNKNOWN" : expiry.isBefore(Instant.now()) ? "EXPIRED"
                : expiry.isBefore(Instant.now().plusSeconds(86400)) ? "EXPIRING" : "VALID";
        return new Connection(c.key(), c.provider(), c.category(), c.name(), c.enabled(), mode(c.category()),
                c.createdAt(), expiry, status, store.diagnostic(state));
    }

    void lock(String tenant, SecretConnection c) {
        String table = switch (c.category()) {
            case "CRM" -> "crm_connection";
            case "CALENDAR" -> "calendar_connection";
            default -> "data_source_connection";
        };
        var ids = store.jdbc.queryForList("SELECT id FROM " + table + " WHERE tenant_id=? AND id=? FOR UPDATE", Long.class, tenant, c.id());
        if (ids.isEmpty()) throw new EntityNotFoundException("Connection changed; reload and try again");
        store.ensure(tenant, c.key(), c.id(), c.provider());
    }
}
