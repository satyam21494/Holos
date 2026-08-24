package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qa_rubric_audit")
public class RubricAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id; @Column(nullable = false, unique = true) private String auditId; @Column(nullable = false) private String tenantId; @Column(nullable = false) private String rubricId; private String versionId; @Column(nullable = false) private String action; private String actor; @Column(columnDefinition = "TEXT") private String detailsJson; @Column(nullable = false) private Instant occurredAt;
    protected RubricAudit() {}
    public RubricAudit(String tenantId, String rubricId, String versionId, String action, String actor, String detailsJson) { this.auditId = "qaa_" + UUID.randomUUID(); this.tenantId = tenantId; this.rubricId = rubricId; this.versionId = versionId; this.action = action; this.actor = actor; this.detailsJson = detailsJson; this.occurredAt = Instant.now(); }
    public String getAuditId() { return auditId; } public String getTenantId() { return tenantId; } public String getRubricId() { return rubricId; } public String getVersionId() { return versionId; } public String getAction() { return action; } public String getActor() { return actor; } public String getDetailsJson() { return detailsJson; } public Instant getOccurredAt() { return occurredAt; }
}
