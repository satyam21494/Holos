package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qa_rubric_version")
public class RubricVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id; @Column(nullable = false, unique = true) private String versionId; @Column(nullable = false) private String rubricId; @Column(nullable = false) private String tenantId; @Column(nullable = false) private int versionNumber; @Column(nullable = false, columnDefinition = "TEXT") private String criteriaJson; @Enumerated(EnumType.STRING) @Column(nullable = false) private RubricVersionStatus status; private String changeNote; private String createdBy; @Column(nullable = false) private Instant createdAt; private Instant publishedAt;
    protected RubricVersion() {}
    public RubricVersion(String tenantId, String rubricId, int number, String criteriaJson, String changeNote, String actor) { this.versionId = "qrv_" + UUID.randomUUID(); this.tenantId = tenantId; this.rubricId = rubricId; this.versionNumber = number; this.criteriaJson = criteriaJson; this.changeNote = changeNote; this.createdBy = actor; this.status = RubricVersionStatus.DRAFT; this.createdAt = Instant.now(); }
    public void publish() { status = RubricVersionStatus.LIVE; publishedAt = Instant.now(); }
    public void autosave(String criteriaJson, String note, String actor) { this.criteriaJson = criteriaJson; this.changeNote = note; this.createdBy = actor; }
    public String getVersionId() { return versionId; } public String getRubricId() { return rubricId; } public String getTenantId() { return tenantId; } public int getVersionNumber() { return versionNumber; } public String getCriteriaJson() { return criteriaJson; } public RubricVersionStatus getStatus() { return status; } public String getChangeNote() { return changeNote; } public String getCreatedBy() { return createdBy; } public Instant getCreatedAt() { return createdAt; } public Instant getPublishedAt() { return publishedAt; }
}
