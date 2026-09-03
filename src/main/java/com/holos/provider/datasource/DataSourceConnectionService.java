package com.holos.provider.datasource;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.security.AuthenticatedActor;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DataSourceConnectionService {
    private final DataSourceConnectionRepository repository;
    private final EventPublisher events;
    private com.holos.integrationsconsole.IntegrationSafety integrationSafety;
    @org.springframework.beans.factory.annotation.Autowired
    public void setIntegrationSafety(com.holos.integrationsconsole.IntegrationSafety safety) { this.integrationSafety = safety; }
    public DataSourceConnectionService(DataSourceConnectionRepository repository, EventPublisher events) {
        this.repository = repository; this.events = events;
    }
    @Transactional
    public DataSourceConnection connect(
            String tenantId, String name, ConnectDataSourceRequest request, Authentication authentication
    ) {
        validateName(name);
        if (request.provider() == null || request.accessToken() == null || request.accessToken().isBlank())
            throw new IllegalArgumentException("provider and accessToken are required");
        if (integrationSafety != null) {
            integrationSafety.validateSetup(request.provider().name(), request.accessToken(), request.secondaryCredential(), request.apiDomain());
            integrationSafety.beforeChange(tenantId, "datasource:" + name);
        }
        DataSourceConnection replacement = new DataSourceConnection(tenantId, name.trim(), request.provider(),
                request.accessToken(), request.secondaryCredential(), request.apiDomain(), request.configurationJson(),
                request.readOnly() == null || request.readOnly());
        Instant now = Instant.now();
        repository.findByTenantIdAndName(tenantId, name).ifPresent(existing -> {
            replacement.preserveOriginalCreatedAt(existing.getCreatedAt());
            replacement.markRotated(now, AuthenticatedActor.resolve(authentication, request.rotatedBy()));
            repository.delete(existing);
            repository.flush();
        });
        DataSourceConnection saved = repository.saveAndFlush(replacement);
        if (integrationSafety != null) integrationSafety.connected(tenantId, "datasource:" + name, saved.getId(), request.provider().name(),
                AuthenticatedActor.resolve(authentication, request.rotatedBy()));
        events.publish(DomainEvent.forTenant("datasource.connection.created", name, tenantId,
                Map.of("name", name.trim(), "provider", request.provider().name())));
        return saved;
    }
    @Transactional(readOnly = true)
    public List<DataSourceConnection> list(String tenantId) { return repository.findAllByTenantIdOrderByNameAsc(tenantId); }
    @Transactional
    public void disconnect(String tenantId, String name) {
        if (integrationSafety != null) integrationSafety.beforeChange(tenantId, "datasource:" + name);
        DataSourceConnection connection = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new EntityNotFoundException("No data source named " + name + " for tenant: " + tenantId));
        repository.delete(connection);
        if (integrationSafety != null) integrationSafety.disconnected(tenantId, "datasource:" + name, AuthenticatedActor.resolve(
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(), null));
        events.publish(DomainEvent.forTenant("datasource.connection.deleted", name, tenantId,
                Map.of("name", name, "provider", connection.getProvider().name())));
    }
    private void validateName(String name) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,79}"))
            throw new IllegalArgumentException("name must be 1-80 characters using letters, digits, '.', '_' or '-'");
    }
}
