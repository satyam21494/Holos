package com.holos.security.sso;

import java.time.Instant;

/**
 * {@code oidcClientSecret} is masked, the same discipline {@code CrmConnectionResponse} already
 * applies to {@code accessToken}. The SAML certificate is not masked -- it is an X.509
 * <em>public</em> certificate, not a secret; that is the entire point of asymmetric verification
 * credentials.
 */
public record SsoConnectionResponse(
        SsoProtocol protocol,
        String oidcIssuerUri,
        String oidcClientId,
        String maskedOidcClientSecret,
        String samlAssertingPartyEntityId,
        String samlAssertingPartySsoUrl,
        String samlAssertingPartyCertificate,
        boolean enabled,
        Instant createdAt
) {

    public static SsoConnectionResponse from(SsoConnection connection) {
        return new SsoConnectionResponse(
                connection.getProtocol(),
                connection.getOidcIssuerUri(),
                connection.getOidcClientId(),
                mask(connection.getOidcClientSecret()),
                connection.getSamlAssertingPartyEntityId(),
                connection.getSamlAssertingPartySsoUrl(),
                connection.getSamlAssertingPartyCertificate(),
                connection.isEnabled(),
                connection.getCreatedAt()
        );
    }

    private static String mask(String secret) {
        if (secret == null || secret.length() <= 4) {
            return secret == null ? null : "*".repeat(secret.length());
        }
        return "*".repeat(secret.length() - 4) + secret.substring(secret.length() - 4);
    }
}
