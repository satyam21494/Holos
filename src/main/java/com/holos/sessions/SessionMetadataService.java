package com.holos.sessions;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionMetadataService {

    private final SessionMetadataRepository repository;
    private final CallSessionRepository callSessions;
    private final ObjectMapper objectMapper;
    private final EventPublisher eventPublisher;

    public SessionMetadataService(SessionMetadataRepository repository, CallSessionRepository callSessions,
                                  ObjectMapper objectMapper, EventPublisher eventPublisher) {
        this.repository = repository;
        this.callSessions = callSessions;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public SessionMetadata upsert(String tenantId, String sessionId, MetadataRequest request) {
        callSessions.findBySessionIdAndTenantId(sessionId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId));
        String json = json(request.metadata());
        Optional<SessionMetadata> existing = repository.findByTenantIdAndSessionId(tenantId, sessionId);
        SessionMetadata metadata = existing.orElseGet(() -> new SessionMetadata(tenantId, sessionId, request.userId(), request.customerId(),
                request.channel(), request.provider(), json));
        if (existing.isPresent()) {
            metadata.update(request.userId(), request.customerId(), request.channel(), request.provider(), json);
        }
        SessionMetadata saved = repository.save(metadata);
        eventPublisher.publish(DomainEvent.forTenant("SessionMetadataInjected", sessionId, tenantId,
                Map.of("userId", value(request.userId()), "channel", value(request.channel()))));
        return saved;
    }

    public SessionMetadata require(String tenantId, String sessionId) {
        return repository.findByTenantIdAndSessionId(tenantId, sessionId)
                .orElseThrow(() -> new EntityNotFoundException("No metadata for call: " + sessionId));
    }

    private String json(Map<String, String> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata == null ? Map.of() : metadata);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Session metadata must be JSON serializable", exception);
        }
    }

    private String value(String value) { return value == null ? "" : value; }

    public record MetadataRequest(String userId, String customerId, String channel, String provider,
                                  Map<String, String> metadata) { }

    public record MetadataResponse(String tenantId, String sessionId, String userId, String customerId,
                                   String channel, String provider, Map<String, String> metadata,
                                   java.time.Instant createdAt, java.time.Instant updatedAt) {
        public static MetadataResponse from(SessionMetadata source, ObjectMapper objectMapper) {
            try {
                Map<String, String> metadata = objectMapper.readValue(source.getMetadataJson(),
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, String.class));
                return new MetadataResponse(source.getTenantId(), source.getSessionId(), source.getUserId(),
                        source.getCustomerId(), source.getChannel(), source.getProvider(), metadata,
                        source.getCreatedAt(), source.getUpdatedAt());
            } catch (JsonProcessingException exception) {
                return new MetadataResponse(source.getTenantId(), source.getSessionId(), source.getUserId(),
                        source.getCustomerId(), source.getChannel(), source.getProvider(), Map.of(),
                        source.getCreatedAt(), source.getUpdatedAt());
            }
        }
    }
}
