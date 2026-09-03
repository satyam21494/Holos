package com.holos.provider.telephony;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class DltWorkspaceDtos {
    private DltWorkspaceDtos() { }
    public record ImportRequest(DltPlatform dltPlatform, String companyName, String gstNumber, String panNumber,
                                String authorizedSignatoryName, String principalEntityId, String senderId,
                                String templateId, String templateText, String category,
                                TelephonyCredentialProvider provider, List<String> agentIds, boolean activate,
                                boolean confirmed) { }
    public record DraftRequest(Map<String, Object> values, Long expectedRevision) { }
    public record Draft(Map<String, Object> values, long revision, String updatedBy, Instant updatedAt) { }
    public record ResourceRequest(String name, String senderId, String externalId, String provider, String category,
                                  String contentText, List<String> variables, List<String> agentIds, Long expectedRevision) { }
    public record TransitionRequest(String action, String externalId, String rejectionReason, boolean confirmed,
                                    Long expectedRevision) { }
    public record Resource(String id, String resourceType, String name, String status, String senderId,
                           String externalId, String provider, String category, String contentText,
                           List<String> variables, List<String> agentIds, String rejectionReason,
                           Instant submittedAt, Instant decidedAt, Instant createdAt, Instant updatedAt, long revision) { }
    public record Evidence(String id, String stepKey, String fileName, String mediaType, long byteSize,
                           String sha256, String uploadedBy, Instant uploadedAt) { }
    public record ReminderRequest(String stepKey, Instant scheduledFor, String note) { }
    public record Reminder(String id, String stepKey, Instant scheduledFor, String note, String status,
                           String createdBy, Instant createdAt, Instant completedAt) { }
    public record PreviewRequest(String templateId, Map<String, String> variables) { }
    public record Preview(String renderedText, String encoding, int characters, int segments,
                          List<String> missingVariables, boolean exactApprovedTemplateShape, List<String> warnings) { }
    public record ReadinessRequest(String toPhoneNumber, String templateId, Map<String, String> variables) { }
    public record Check(String key, boolean passed, String message) { }
    public record Readiness(boolean ready, List<Check> checks, Preview preview) { }
    public record TestSendRequest(String toPhoneNumber, String templateId, Map<String, String> variables,
                                  boolean confirmed) { }
    public record Audit(String id, String action, String resourceType, String resourceId, String previousStatus,
                        String newStatus, String actor, String summary, Instant occurredAt) { }
}
