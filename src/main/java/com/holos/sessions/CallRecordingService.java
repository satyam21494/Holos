package com.holos.sessions;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallRecordingService {
    private final CallRecordingMetadataRepository recordings;
    private final CallSessionRepository sessions;
    private final EventPublisher events;
    public CallRecordingService(CallRecordingMetadataRepository recordings, CallSessionRepository sessions, EventPublisher events) { this.recordings = recordings; this.sessions = sessions; this.events = events; }
    public List<CallRecordingMetadata> list(String tenantId, String sessionId) {
        requireSession(tenantId, sessionId);
        List<CallRecordingMetadata> scoped = recordings.findByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId);
        return scoped.isEmpty() ? recordings.findBySessionIdOrderByCreatedAtDesc(sessionId).stream().filter(r -> r.getTenantId() == null).toList() : scoped;
    }
    @Transactional public CallRecordingMetadata ingest(String tenantId, String sessionId, RecordingCallback callback) {
        requireSession(tenantId, sessionId);
        CallRecordingMetadata metadata = new CallRecordingMetadata(tenantId, sessionId, callback.provider(), callback.providerRecordingId(), callback.storageUri(), callback.durationSeconds(), callback.consentCaptured());
        CallRecordingMetadata saved = recordings.save(metadata);
        events.publish(DomainEvent.forTenant("CallRecordingCaptured", sessionId, tenantId, Map.of("provider", callback.provider(), "recordingId", callback.providerRecordingId())));
        return saved;
    }
    @Transactional public void markExportRequested(String tenantId, String sessionId) { list(tenantId, sessionId).forEach(recording -> recording.markExportRequested(Instant.now())); }
    private void requireSession(String tenantId, String sessionId) { sessions.findBySessionIdAndTenantId(sessionId, tenantId).orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId)); }
    public record RecordingCallback(String provider, String providerRecordingId, String storageUri, Long durationSeconds, boolean consentCaptured) { }
}
