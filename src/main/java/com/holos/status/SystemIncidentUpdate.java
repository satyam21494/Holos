package com.holos.status;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/** One entry in {@link SystemIncident}'s real timeline -- "Investigating -> Identified ->
 * Monitoring -> Resolved," each with its own message and timestamp, not a single mutable message
 * that loses history every time it's edited. The first update is created alongside the incident
 * itself ({@link SystemStatusService#createIncident}); every later one moves the incident's own
 * {@link SystemIncident#getStatus()} forward too. */
@Entity
@Table(name = "system_incident_update")
public class SystemIncidentUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_id", nullable = false, updatable = false)
    private Long incidentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SystemIncidentStatus status;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(name = "posted_by", nullable = false, length = 160)
    private String postedBy;

    @Column(name = "posted_at", nullable = false, updatable = false)
    private Instant postedAt;

    protected SystemIncidentUpdate() {
    }

    public SystemIncidentUpdate(Long incidentId, SystemIncidentStatus status, String message, String postedBy) {
        this.incidentId = Objects.requireNonNull(incidentId, "incidentId");
        this.status = Objects.requireNonNull(status, "status");
        this.message = Objects.requireNonNull(message, "message");
        this.postedBy = Objects.requireNonNull(postedBy, "postedBy");
    }

    @PrePersist
    void prePersist() {
        this.postedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public SystemIncidentStatus getStatus() { return status; }
    public String getMessage() { return message; }
    public String getPostedBy() { return postedBy; }
    public Instant getPostedAt() { return postedAt; }
}
