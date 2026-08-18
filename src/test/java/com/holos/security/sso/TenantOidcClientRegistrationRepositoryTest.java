package com.holos.security.sso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.ClientRegistration;

/**
 * Against a real local {@code HttpServer} serving a real OIDC discovery document -- the same
 * "wire contract, not a mock" discipline every other HTTP-backed provider integration in this
 * codebase already follows. {@link TenantOidcClientRegistrationRepository} uses Spring Security's
 * own {@code ClientRegistrations.fromIssuerLocation}, so this test proves real OIDC discovery
 * against a real HTTP endpoint actually resolves into a usable {@link ClientRegistration}.
 */
class TenantOidcClientRegistrationRepositoryTest {

    private HttpServer server;
    private String issuer;
    private final SsoConnectionRepository ssoConnectionRepository = mock(SsoConnectionRepository.class);
    private TenantOidcClientRegistrationRepository repository;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        issuer = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/.well-known/openid-configuration", exchange -> {
            String body = """
                    {
                      "issuer": "%1$s",
                      "authorization_endpoint": "%1$s/authorize",
                      "token_endpoint": "%1$s/token",
                      "jwks_uri": "%1$s/jwks",
                      "userinfo_endpoint": "%1$s/userinfo",
                      "response_types_supported": ["code"],
                      "subject_types_supported": ["public"],
                      "id_token_signing_alg_values_supported": ["RS256"]
                    }
                    """.formatted(issuer);
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        repository = new TenantOidcClientRegistrationRepository(ssoConnectionRepository);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void resolvesARealClientRegistrationViaLiveOidcDiscovery() {
        SsoConnection connection = SsoConnection.oidc("sso-oidc-live", issuer, "client-live", "secret-live");
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-oidc-live")).thenReturn(Optional.of(connection));

        ClientRegistration registration = repository.findByRegistrationId("sso-oidc-live");

        assertThat(registration).isNotNull();
        assertThat(registration.getRegistrationId()).isEqualTo("sso-oidc-live");
        assertThat(registration.getClientId()).isEqualTo("client-live");
        assertThat(registration.getProviderDetails().getAuthorizationUri()).isEqualTo(issuer + "/authorize");
        assertThat(registration.getProviderDetails().getTokenUri()).isEqualTo(issuer + "/token");
        assertThat(registration.getProviderDetails().getJwkSetUri()).isEqualTo(issuer + "/jwks");
    }

    @Test
    void aSecondLookupReusesTheCachedRegistrationInsteadOfRediscovering() {
        SsoConnection connection = SsoConnection.oidc("sso-oidc-cache", issuer, "client-cache", "secret-cache");
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-oidc-cache")).thenReturn(Optional.of(connection));

        ClientRegistration first = repository.findByRegistrationId("sso-oidc-cache");
        server.stop(0);
        ClientRegistration second = repository.findByRegistrationId("sso-oidc-cache");

        assertThat(second).isSameAs(first);
    }

    @Test
    void aTenantWithNoSsoConnectionResolvesToNull() {
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-oidc-missing")).thenReturn(Optional.empty());

        assertThat(repository.findByRegistrationId("sso-oidc-missing")).isNull();
    }

    @Test
    void aSamlConnectionForThisTenantIdIsNotResolvedAsOidc() {
        SsoConnection samlConnection = SsoConnection.saml("sso-oidc-wrong-protocol", "entity", "https://sso.example.com", "cert");
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-oidc-wrong-protocol")).thenReturn(Optional.of(samlConnection));

        assertThat(repository.findByRegistrationId("sso-oidc-wrong-protocol")).isNull();
    }
}
