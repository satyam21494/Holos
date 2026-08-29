package com.holos.provider.calendar;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import java.time.Instant;
import java.util.Objects;

/** {@link #accessToken}/{@link #secondaryCredential} are encrypted at rest via
 * {@link EncryptedCredentialConverter} -- see {@code com.holos.provider.crm.CrmConnection}'s own
 * javadoc for the full story (V49's own comment named this table as an explicit pre-launch gap,
 * closed by V54). */
@Entity
@Table(name = "calendar_connection")
public class CalendarConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CalendarProvider provider;

    @Column(name = "access_token", nullable = false, length = 4000)
    @Convert(converter = EncryptedCredentialConverter.class)
    private String accessToken;

    @Column(name = "secondary_credential", length = 500)
    @Convert(converter = EncryptedCredentialConverter.class)
    private String secondaryCredential;

    @Column(name = "api_domain", length = 500)
    private String apiDomain;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "rotated_at")
    private Instant rotatedAt;

    @Column(name = "rotated_by", length = 120)
    private String rotatedBy;

    protected CalendarConnection() {
    }

    public CalendarConnection(String tenantId, CalendarProvider provider, String accessToken,
                              String secondaryCredential, String apiDomain) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.accessToken = Objects.requireNonNull(accessToken, "accessToken");
        this.secondaryCredential = secondaryCredential;
        this.apiDomain = apiDomain;
        this.enabled = true;
    }

    @PrePersist
    void prePersist() {
        // Only defaults when unset -- preserveOriginalCreatedAt (below) may already have set this
        // before save() triggers the insert, and must survive it.
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /** C4: a real rotation audit trail. Called by {@code CalendarConnectionService} on this new
     * row after a prior connection for the same tenant existed and was replaced. */
    void markRotated(Instant when, String actor) {
        this.rotatedAt = Objects.requireNonNull(when, "when");
        this.rotatedBy = actor;
    }

    /** Carries the original row's {@code createdAt} onto its replacement, so "first connected"
     * survives a rotation instead of resetting -- see {@link #prePersist}. */
    void preserveOriginalCreatedAt(Instant originalCreatedAt) {
        this.createdAt = Objects.requireNonNull(originalCreatedAt, "originalCreatedAt");
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public CalendarProvider getProvider() { return provider; }
    public String getAccessToken() { return accessToken; }
    public String getSecondaryCredential() { return secondaryCredential; }
    public String getApiDomain() { return apiDomain; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRotatedAt() { return rotatedAt; }
    public String getRotatedBy() { return rotatedBy; }
}
