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
    public CalendarConnectionService(CalendarConnectionRepository repository, EventPublisher events) {
        this.repository = repository; this.events = events;
    }
    @Transactional
    public CalendarConnection connect(String tenantId, CalendarProvider provider, String accessToken,
                                      String secondaryCredential, String apiDomain,
                                      Authentication authentication, String rotatedByFallback) {
        CalendarConnection replacement = new CalendarConnection(tenantId, provider, accessToken,
                secondaryCredential, apiDomain);
        Instant now = Instant.now();
        repository.findByTenantId(tenantId).ifPresent(existing -> {
            replacement.preserveOriginalCreatedAt(existing.getCreatedAt());
            replacement.markRotated(now, AuthenticatedActor.resolve(authentication, rotatedByFallback));
            repository.delete(existing);
            repository.flush();
        });
        CalendarConnection saved = repository.save(replacement);
        events.publish(DomainEvent.forTenant("calendar.connection.created", tenantId, tenantId,
                Map.of("provider", provider.name())));
        return saved;
    }
    public Optional<CalendarConnection> find(String tenantId) { return repository.findByTenantId(tenantId); }
    @Transactional
    public void disconnect(String tenantId) {
        CalendarConnection connection = repository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No calendar connection for tenant: " + tenantId));
        repository.delete(connection);
        events.publish(DomainEvent.forTenant("calendar.connection.deleted", tenantId, tenantId,
                Map.of("provider", connection.getProvider().name())));
    }
}
