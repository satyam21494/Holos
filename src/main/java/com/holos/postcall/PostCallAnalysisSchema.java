package com.holos.postcall;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A tenant's own named post-call extraction schema — declares what to pull out of a finished call's
 * transcript, not how (evaluation against a transcript is separate, not-yet-built work). Storing this
 * as data rather than code follows the same move Stage 2 made for workflows and Stage 3 made for
 * tools: a tenant adds or changes a schema without a code deploy.
 */
@Entity
@Table(name = "post_call_analysis_schema")
public class PostCallAnalysisSchema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "schema_id", nullable = false, unique = true, updatable = false, length = 80)
    private String schemaId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "fields_json", nullable = false, length = 8000)
    private String fieldsJson;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PostCallAnalysisSchema() {
    }

    public PostCallAnalysisSchema(String tenantId, String name, String description, String fieldsJson) {
        this.schemaId = "pcas_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description;
        this.fieldsJson = Objects.requireNonNull(fieldsJson, "fieldsJson");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void disable() {
        this.enabled = false;
    }

    public Long getId() {
        return id;
    }

    public String getSchemaId() {
        return schemaId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getFieldsJson() {
        return fieldsJson;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
