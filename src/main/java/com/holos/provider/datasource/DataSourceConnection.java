package com.holos.provider.datasource;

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
import jakarta.persistence.UniqueConstraint;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import java.time.Instant;
import java.util.Objects;

/** {@link #accessToken}/{@link #secondaryCredential} are encrypted at rest via
 * {@link EncryptedCredentialConverter} -- see {@code com.holos.provider.crm.CrmConnection}'s own
 * javadoc for the full story (V49's own comment named this table as an explicit pre-launch gap,
 * closed by V54). */
@Entity
@Table(name = "data_source_connection", uniqueConstraints = @UniqueConstraint(name = "uk_data_source_tenant_name", columnNames = {"tenant_id", "name"}))
public class DataSourceConnection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false, length = 80)
    private String tenantId;
    @Column(nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DataSourceProvider provider;
    @Column(name = "access_token", nullable = false, length = 4000)
    @Convert(converter = EncryptedCredentialConverter.class)
    private String accessToken;
    @Column(name = "secondary_credential", length = 1000)
    @Convert(converter = EncryptedCredentialConverter.class)
    private String secondaryCredential;
    @Column(name = "api_domain", length = 1000)
    private String apiDomain;
    @Column(name = "configuration_json", columnDefinition = "TEXT")
    private String configurationJson;
    @Column(name = "read_only", nullable = false)
    private boolean readOnly;
    @Column(nullable = false)
    private boolean enabled;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DataSourceConnection() { }

    public DataSourceConnection(String tenantId, String name, DataSourceProvider provider, String accessToken,
                                String secondaryCredential, String apiDomain, String configurationJson, boolean readOnly) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.accessToken = Objects.requireNonNull(accessToken, "accessToken");
        this.secondaryCredential = secondaryCredential;
        this.apiDomain = apiDomain;
        this.configurationJson = configurationJson;
        this.readOnly = readOnly;
        this.enabled = true;
    }

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getName() { return name; }
    public DataSourceProvider getProvider() { return provider; }
    public String getAccessToken() { return accessToken; }
    public String getSecondaryCredential() { return secondaryCredential; }
    public String getApiDomain() { return apiDomain; }
    public String getConfigurationJson() { return configurationJson; }
    public boolean isReadOnly() { return readOnly; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
}
