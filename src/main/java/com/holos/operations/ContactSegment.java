package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "contact_segment")
public class ContactSegment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id; @Column(nullable = false, unique = true) private String segmentId; @Column(nullable = false) private String tenantId; @Column(nullable = false) private String name; @Column(nullable = false, columnDefinition = "TEXT") private String criteriaJson; @Column(nullable = false) private Instant createdAt; @Column(nullable = false) private Instant updatedAt;
    protected ContactSegment() {}
    public ContactSegment(String tenantId, String name, String criteriaJson) { this.segmentId = "seg_" + UUID.randomUUID(); this.tenantId = tenantId; this.name = name; this.criteriaJson = criteriaJson; this.createdAt = Instant.now(); this.updatedAt = this.createdAt; }
    public Long getId() { return id; } public String getSegmentId() { return segmentId; } public String getTenantId() { return tenantId; } public String getName() { return name; } public String getCriteriaJson() { return criteriaJson; } public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
