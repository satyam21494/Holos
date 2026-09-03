package com.holos.provider.calendar;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.security.AuthenticatedActor;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CalendarConnectionService {
    private final CalendarConnectionRepository repository;
    private final EventPublisher events;
    private com.holos.integrationsconsole.IntegrationSafety integrationSafety;
    @org.springframework.beans.factory.annotation.Autowired
    public void setIntegrationSafety(com.holos.integrationsconsole.IntegrationSafety safety) { this.integrationSafety = safety; }
    public CalendarConnectionService(CalendarConnectionRepository repository, EventPublisher events) {
        this.repository = repository; this.events = events;
    }
    @Transactional
    public CalendarConnection connect(String tenantId, CalendarProvider provider, String accessToken,
                                      String secondaryCredential, String apiDomain,
                                      Authentication authentication, String rotatedByFallback) {
        if (integrationSafety != null) {
            integrationSafety.validateSetup(provider == null ? null : provider.name(), accessToken, secondaryCredential, apiDomain);
            integrationSafety.beforeChange(tenantId, "calendar");
        }
        CalendarConnection replacement = new CalendarConnection(tenantId, provider, accessToken,
                secondaryCredential, apiDomain);
        Instant now = Instant.now();
        repository.findByTenantId(tenantId).ifPresent(existing -> {
            replacement.preserveOriginalCreatedAt(existing.getCreatedAt());
            replacement.markRotated(now, AuthenticatedActor.resolve(authentication, rotatedByFallback));
            repository.delete(existing);
            repository.flush();
        });
        CalendarConnection saved = repository.saveAndFlush(replacement);
        if (integrationSafety != null) integrationSafety.connected(tenantId, "calendar", saved.getId(), provider.name(),
                AuthenticatedActor.resolve(authentication, rotatedByFallback));
        events.publish(DomainEvent.forTenant("calendar.connection.created", tenantId, tenantId,
                Map.of("provider", provider.name())));
        return saved;
    }
    public Optional<CalendarConnection> find(String tenantId) { return repository.findByTenantId(tenantId); }
    @Transactional
    public void disconnect(String tenantId) {
        if (integrationSafety != null) integrationSafety.beforeChange(tenantId, "calendar");
        CalendarConnection connection = repository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No calendar connection for tenant: " + tenantId));
        repository.delete(connection);
        if (integrationSafety != null) integrationSafety.disconnected(tenantId, "calendar", AuthenticatedActor.resolve(
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(), null));
        events.publish(DomainEvent.forTenant("calendar.connection.deleted", tenantId, tenantId,
                Map.of("provider", connection.getProvider().name())));
    }
}
