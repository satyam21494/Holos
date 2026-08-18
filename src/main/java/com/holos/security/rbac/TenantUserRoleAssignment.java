package com.holos.security.rbac;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;

/**
 * The tenant-scoped role assignment store this codebase has never had. Its absence was already
 * named explicitly in {@code docs/production-readiness-delta.md}: "{@code TENANT_ADMIN}/
 * {@code AGENT_DESIGNER} are declared in the authorization rules but no tenant-scoped role
 * assignment store exists yet — today they can only arrive via JWT claims." This is that store,
 * and {@link com.holos.security.JwtRoleAuthoritiesConverter} is what actually lets a JWT claim
 * populate it in practice (no converter previously existed to map any claim to a {@code ROLE_*}
 * authority at all — a JWT bearer token could not reach a tenant-scoped route before this).
 *
 * <p>{@link #subject} is the stable identifier an authentication mechanism presents for a human:
 * an OIDC email claim, a SAML NameID, or a JWT {@code sub}/{@code email} claim — never a Holos
 * internal id, since none of those external identity systems know one.
 */
@Entity
@Table(name = "tenant_user_role", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "subject"}))
public class TenantUserRoleAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, updatable = false, length = 254)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TenantRole role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TenantUserRoleAssignment() {
    }

    public TenantUserRoleAssignment(String tenantId, String subject, TenantRole role) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.subject = Objects.requireNonNull(subject, "subject");
        this.role = Objects.requireNonNull(role, "role");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void changeRole(TenantRole role) {
        this.role = Objects.requireNonNull(role, "role");
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSubject() {
        return subject;
    }

    public TenantRole getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
