package com.holos.security.sso;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistrations;
import org.springframework.stereotype.Component;

/**
 * Resolves one OIDC {@link ClientRegistration} per tenant from that tenant's own
 * {@link SsoConnection} row, with the registration id being the tenant id directly (so
 * {@code /oauth2/authorization/{tenantId}} is the real login-start URL a tenant's users hit, no
 * separate registration identifier to look up first).
 *
 * <p>Registration is built via {@link ClientRegistrations#fromIssuerLocation}, Spring Security's
 * own OIDC discovery mechanism -- a real HTTP call to
 * {@code {issuerUri}/.well-known/openid-configuration}, the same discovery every real OIDC relying
 * party performs, not a hand-assembled set of endpoint URLs guessed from convention.
 *
 * <p>Discovery is a real network round trip, so the built {@link ClientRegistration} is cached per
 * tenant; the cache key includes the configured issuer URI, so reconnecting a tenant's SSO to a
 * different IdP naturally invalidates the stale entry on the next lookup rather than needing an
 * explicit cache-eviction hook.
 */
@Component
public class TenantOidcClientRegistrationRepository implements ClientRegistrationRepository {

    private final SsoConnectionRepository ssoConnectionRepository;
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public TenantOidcClientRegistrationRepository(SsoConnectionRepository ssoConnectionRepository) {
        this.ssoConnectionRepository = ssoConnectionRepository;
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        SsoConnection connection = ssoConnectionRepository.findByTenantIdAndEnabledTrue(registrationId).orElse(null);
        if (connection == null || connection.getProtocol() != SsoProtocol.OIDC) {
            return null;
        }

        CacheEntry cached = cache.get(registrationId);
        if (cached != null && cached.issuerUri.equals(connection.getOidcIssuerUri())) {
            return cached.registration;
        }

        ClientRegistration registration = ClientRegistrations.fromIssuerLocation(connection.getOidcIssuerUri())
                .registrationId(registrationId)
                .clientId(connection.getOidcClientId())
                .clientSecret(connection.getOidcClientSecret())
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .build();
        cache.put(registrationId, new CacheEntry(connection.getOidcIssuerUri(), registration));
        return registration;
    }

    private record CacheEntry(String issuerUri, ClientRegistration registration) {
    }
}
