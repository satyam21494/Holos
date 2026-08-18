package com.holos.security.sso;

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

/**
 * One SSO connection per tenant, mirroring {@code CrmConnection}'s "one at a time, replace not
 * accumulate" shape. The registration id every Spring Security SSO endpoint uses
 * ({@code /oauth2/authorization/{registrationId}}, {@code /saml2/authenticate/{registrationId}})
 * is this row's {@link #tenantId} directly — {@link TenantOidcClientRegistrationRepository} and
 * {@link TenantSamlRelyingPartyRegistrationRepository} both resolve by that id, so a tenant never
 * needs to know or supply a separate registration identifier.
 *
 * <p>OIDC and SAML fields are both nullable columns on the same row rather than the generic
 * {@code accessToken}/{@code secondaryCredential}/{@code apiDomain} shape {@code CrmConnection}
 * uses -- the two protocols need genuinely different numbers of fields (three each, no natural
 * 1:1 overlap), so distinct columns are clearer than overloading three generic ones.
 */
@Entity
@Table(name = "sso_connection")
public class SsoConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, unique = true, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SsoProtocol protocol;

    @Column(name = "oidc_issuer_uri", length = 500)
    private String oidcIssuerUri;

    @Column(name = "oidc_client_id", length = 200)
    private String oidcClientId;

    @Column(name = "oidc_client_secret", length = 500)
    private String oidcClientSecret;

    @Column(name = "saml_asserting_party_entity_id", length = 500)
    private String samlAssertingPartyEntityId;

    @Column(name = "saml_asserting_party_sso_url", length = 500)
    private String samlAssertingPartySsoUrl;

    @Column(name = "saml_asserting_party_certificate", length = 4000)
    private String samlAssertingPartyCertificate;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SsoConnection() {
    }

    public static SsoConnection oidc(String tenantId, String issuerUri, String clientId, String clientSecret) {
        SsoConnection connection = new SsoConnection();
        connection.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        connection.protocol = SsoProtocol.OIDC;
        connection.oidcIssuerUri = Objects.requireNonNull(issuerUri, "issuerUri");
        connection.oidcClientId = Objects.requireNonNull(clientId, "clientId");
        connection.oidcClientSecret = Objects.requireNonNull(clientSecret, "clientSecret");
        connection.enabled = true;
        return connection;
    }

    public static SsoConnection saml(String tenantId, String assertingPartyEntityId, String assertingPartySsoUrl, String assertingPartyCertificatePem) {
        SsoConnection connection = new SsoConnection();
        connection.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        connection.protocol = SsoProtocol.SAML;
        connection.samlAssertingPartyEntityId = Objects.requireNonNull(assertingPartyEntityId, "assertingPartyEntityId");
        connection.samlAssertingPartySsoUrl = Objects.requireNonNull(assertingPartySsoUrl, "assertingPartySsoUrl");
        connection.samlAssertingPartyCertificate = Objects.requireNonNull(assertingPartyCertificatePem, "assertingPartyCertificatePem");
        connection.enabled = true;
        return connection;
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

    public String getTenantId() {
        return tenantId;
    }

    public SsoProtocol getProtocol() {
        return protocol;
    }

    public String getOidcIssuerUri() {
        return oidcIssuerUri;
    }

    public String getOidcClientId() {
        return oidcClientId;
    }

    public String getOidcClientSecret() {
        return oidcClientSecret;
    }

    public String getSamlAssertingPartyEntityId() {
        return samlAssertingPartyEntityId;
    }

    public String getSamlAssertingPartySsoUrl() {
        return samlAssertingPartySsoUrl;
    }

    public String getSamlAssertingPartyCertificate() {
        return samlAssertingPartyCertificate;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
