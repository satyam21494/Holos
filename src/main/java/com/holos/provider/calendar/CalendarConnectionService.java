package com.holos.provider.calendar;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import java.util.Optional;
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
                                      String secondaryCredential, String apiDomain) {
        repository.findByTenantId(tenantId).ifPresent(existing -> { repository.delete(existing); repository.flush(); });
        CalendarConnection saved = repository.save(new CalendarConnection(tenantId, provider, accessToken,
                secondaryCredential, apiDomain));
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
