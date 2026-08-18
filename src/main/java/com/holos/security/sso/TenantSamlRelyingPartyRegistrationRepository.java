package com.holos.security.sso;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import org.springframework.security.saml2.core.Saml2X509Credential;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistration;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistrationRepository;
import org.springframework.stereotype.Component;

/**
 * Resolves one SAML {@link RelyingPartyRegistration} per tenant from that tenant's own
 * {@link SsoConnection} row, registration id = tenant id -- the real login-start URL is
 * {@code /saml2/authenticate/{tenantId}}, the ACS (assertion consumer service, where the IdP posts
 * the SAML response back) defaults to {@code {baseUrl}/login/saml2/sso/{tenantId}}, Spring
 * Security's own convention.
 *
 * <p>This codebase acts only as the SAML relying party (SP) here, never as an identity provider --
 * it verifies assertions signed by the tenant's own IdP using that IdP's public certificate, it
 * never issues assertions itself. No signing/decryption credential is configured for this relying
 * party (a real, deliberate simplification): AuthnRequests are sent unsigned, and assertions are
 * expected over TLS rather than additionally encrypted. Requiring signed AuthnRequests and
 * encrypted assertions is real, separate hardening work for a production SSO rollout, not silently
 * assumed to already be in place.
 */
@Component
public class TenantSamlRelyingPartyRegistrationRepository implements RelyingPartyRegistrationRepository {

    private static final String SP_ENTITY_ID_TEMPLATE = "{baseUrl}/saml2/service-provider-metadata/{registrationId}";

    private final SsoConnectionRepository ssoConnectionRepository;

    public TenantSamlRelyingPartyRegistrationRepository(SsoConnectionRepository ssoConnectionRepository) {
        this.ssoConnectionRepository = ssoConnectionRepository;
    }

    @Override
    public RelyingPartyRegistration findByRegistrationId(String registrationId) {
        SsoConnection connection = ssoConnectionRepository.findByTenantIdAndEnabledTrue(registrationId).orElse(null);
        if (connection == null || connection.getProtocol() != SsoProtocol.SAML) {
            return null;
        }

        return RelyingPartyRegistration.withRegistrationId(registrationId)
                .entityId(SP_ENTITY_ID_TEMPLATE)
                // No signing credential is configured for this relying party (see this class's own
                // javadoc) -- AuthnRequests must be explicitly marked unsigned, or Spring Security's
                // resolver fails closed looking for a signing credential that was never provided.
                .authnRequestsSigned(false)
                .assertingPartyDetails(party -> party
                        .entityId(connection.getSamlAssertingPartyEntityId())
                        .wantAuthnRequestsSigned(false)
                        .singleSignOnServiceLocation(connection.getSamlAssertingPartySsoUrl())
                        .verificationX509Credentials(credentials -> credentials.add(
                                Saml2X509Credential.verification(parseCertificate(connection.getSamlAssertingPartyCertificate())))))
                .build();
    }

    private X509Certificate parseCertificate(String pem) {
        try {
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            Certificate certificate = factory.generateCertificate(
                    new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8)));
            return (X509Certificate) certificate;
        } catch (CertificateException ex) {
            throw new IllegalStateException("Unable to parse the stored SAML asserting party certificate", ex);
        }
    }
}
