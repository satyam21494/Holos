package com.holos.tools.custom;

import com.holos.provider.telephony.EncryptedCredentialConverter;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "custom_tool_credential")
public class CustomToolCredential {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "credential_id", nullable = false, unique = true, length = 80) private String credentialId;
    @Column(name = "tenant_id", nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 200) private String name;
    @Column(name = "auth_type", nullable = false, length = 20) private String authType;
    @Column(name = "header_name", length = 100) private String headerName;
    @Convert(converter = EncryptedCredentialConverter.class)
    @Column(name = "encrypted_secret", nullable = false, length = 16000) private String secret;
    @Column(name = "allowed_tool_names_json", nullable = false, length = 8000) private String allowedToolNamesJson;
    @Column(name = "allowed_origin", nullable = false, length = 1000) private String allowedOrigin;
    @Column(nullable = false) private boolean enabled = true;
    @Column(name = "expires_at") private Instant expiresAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected CustomToolCredential() {}
    CustomToolCredential(String tenantId) {
        this.tenantId = tenantId;
        this.credentialId = "tcred_" + UUID.randomUUID();
        this.createdAt = Instant.now();
    }
    void update(ToolCredentialRequest request, String names, String origin) {
        name = request.name(); authType = request.authType(); headerName = request.headerName();
        if (request.secret() != null) secret = request.secret();
        allowedToolNamesJson = names; allowedOrigin = origin; expiresAt = request.expiresAt();
        updatedAt = Instant.now();
    }
    void disable() { enabled = false; updatedAt = Instant.now(); }
    public String getCredentialId() { return credentialId; }
    public String getTenantId() { return tenantId; }
    public String getName() { return name; }
    public String getAuthType() { return authType; }
    public String getHeaderName() { return headerName; }
    String secret() { return secret; }
    public String getAllowedToolNamesJson() { return allowedToolNamesJson; }
    public String getAllowedOrigin() { return allowedOrigin; }
    public boolean isEnabled() { return enabled; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
