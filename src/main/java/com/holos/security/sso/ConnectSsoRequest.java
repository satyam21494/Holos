package com.holos.security.sso;

import jakarta.validation.constraints.NotNull;

/**
 * Only the fields for {@link #protocol} are required -- validated in
 * {@link SsoConnectionService#connect}, not via Bean Validation groups, since which fields are
 * required depends entirely on the chosen protocol rather than being a fixed per-field rule.
 */
public record ConnectSsoRequest(
        @NotNull SsoProtocol protocol,
        String oidcIssuerUri,
        String oidcClientId,
        String oidcClientSecret,
        String samlAssertingPartyEntityId,
        String samlAssertingPartySsoUrl,
        String samlAssertingPartyCertificatePem
) {
}
