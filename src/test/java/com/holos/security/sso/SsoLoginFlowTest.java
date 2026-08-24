package com.holos.security.sso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrations;
import org.springframework.security.saml2.provider.service.authentication.DefaultSaml2AuthenticatedPrincipal;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Proves the SSO login flow end to end against a real security-enabled filter chain -- security is
 * disabled in every other test's default profile ({@code src/test/resources/application.yml}), the
 * same reason {@code SecurityConfigTest}/{@code ApiKeyAuthenticationTest} both already re-enable it
 * explicitly for their own tests.
 */
@SpringBootTest(properties = {
        "agent.security.enabled=true",
        "agent.security.sso.enabled=true",
        "agent.security.users.admin.username=admin",
        "agent.security.users.admin.password={noop}admin-pass",
        "agent.security.users.support.username=support",
        "agent.security.users.support.password={noop}support-pass",
        "agent.security.users.operator.username=operator",
        "agent.security.users.operator.password={noop}operator-pass",
        "agent.security.users.auditor.username=auditor",
        "agent.security.users.auditor.password={noop}auditor-pass"
})
@AutoConfigureMockMvc
class SsoLoginFlowTest {

    private static final String TEST_CERTIFICATE_PEM = """
            -----BEGIN CERTIFICATE-----
            MIIDFTCCAf2gAwIBAgIUCxKlWdVuxV0xOV7dtFGJvJLVEVMwDQYJKoZIhvcNAQEL
            BQAwGTEXMBUGA1UEAwwOaG9sb3MtdGVzdC1pZHAwIBcNMjYwODE4MDE0ODA2WhgP
            MjEyNjA3MjUwMTQ4MDZaMBkxFzAVBgNVBAMMDmhvbG9zLXRlc3QtaWRwMIIBIjAN
            BgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA0MqIYYIKVu0yMFrwCz6P503KjwtZ
            3PwSKBCN9IQaDZiq35gr6WgfeKY41uBB1dw6+mdCyT/QDNbvqiWn0eDTh6XeYqbU
            /0gQ3j0Y351/jHgromMHqQVpUTOv8zKuoktnVjxrtkl9Tz8H6ASB81BZtgKVSUu1
            Z0CWMyTThzTAxZx0pLy72yCR1zhb/FVQeSRkC/nP7h8qQn8544Xjpf3+6cSwWoo1
            byvQrLYRDURSI1mmkDCBjDuoHSYbFHTno4QuJr9sEadH8t4S1MLG27rAxyI2Lzci
            W/EflNNys2nDpcBZxkLeaHc32KXgEmox4cxvumc6slpXRIvBurIC9/6XwwIDAQAB
            o1MwUTAdBgNVHQ4EFgQU35OLdFncbXq+0Gimv07ewaprkIswHwYDVR0jBBgwFoAU
            35OLdFncbXq+0Gimv07ewaprkIswDwYDVR0TAQH/BAUwAwEB/zANBgkqhkiG9w0B
            AQsFAAOCAQEApc+huQOWDZFn8Ov3/UBknMa39QhwrZxjd+kCGZ1+Jee7ZxiET59f
            yTJqoLYaB1g5ZNxcWYyCTZFViW6razRGoxFNiCyePXr9B3Ghl886jJ+sJCDxbvAT
            g93poyahc8hk6uhlNH1IJB67Go4Tl1aZuOdGFkn8yb+oycCuZaPxHMONJj9wvGnq
            zh8PK7U3fgFiCX1lZ6vylwvb4FaZM8/IxdXLVNtFdDGXZaS1PALjeu8aUdF6gJ18
            xeWsFaoj9SryAeoNlgY2xaeQneLZkiYb2gnwCW9wUUTIrIOFpbkLiijQ98sX7AmO
            Rz2eAYc5SMcnSfh5kNaUXVkxHBm5CH7mpQ==
            -----END CERTIFICATE-----
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpServer discoveryServer;
    private String issuer;

    @BeforeEach
    void startDiscoveryServer() throws IOException {
        discoveryServer = HttpServer.create(new InetSocketAddress(0), 0);
        issuer = "http://127.0.0.1:" + discoveryServer.getAddress().getPort();
        discoveryServer.createContext("/.well-known/openid-configuration", exchange -> {
            String body = """
                    {
                      "issuer": "%1$s",
                      "authorization_endpoint": "%1$s/authorize",
                      "token_endpoint": "%1$s/token",
                      "jwks_uri": "%1$s/jwks",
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
        discoveryServer.start();
    }

    @AfterEach
    void stopDiscoveryServer() {
        discoveryServer.stop(0);
    }

    @Test
    void startingOidcLoginRedirectsToTheTenantsOwnIdpAuthorizationEndpoint() throws Exception {
        String tenant = "sso-flow-oidc";
        connectOidc(tenant, issuer);

        var result = mockMvc.perform(get("/oauth2/authorization/" + tenant))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        assertThat(location).startsWith(issuer + "/authorize");
    }

    @Test
    void startingSamlLoginRedirectsToTheTenantsOwnIdpSsoUrl() throws Exception {
        String tenant = "sso-flow-saml";
        connectSaml(tenant, "https://idp.example.com/metadata", "https://idp.example.com/sso", TEST_CERTIFICATE_PEM);

        var result = mockMvc.perform(get("/saml2/authenticate/" + tenant))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String location = result.getResponse().getHeader(HttpHeaders.LOCATION);
        assertThat(location).startsWith("https://idp.example.com/sso");
        assertThat(URLDecoder.decode(location, StandardCharsets.UTF_8)).contains("SAMLRequest=");
    }

    @Test
    void anAuthenticatedOidcSessionReachesItsOwnTenantButNotAnother() throws Exception {
        String ownTenant = "sso-flow-oidc-own";
        String otherTenant = "sso-flow-oidc-other";
        connectOidc(ownTenant, issuer);
        onboardViaPlatformAdmin(otherTenant);

        ClientRegistration registration = ClientRegistrations.fromIssuerLocation(issuer)
                .registrationId(ownTenant)
                .clientId("client-x")
                .clientSecret("secret-x")
                .build();

        mockMvc.perform(get("/api/v1/tenants/" + ownTenant + "/sso/connection")
                        .with(oidcLogin().clientRegistration(registration)
                                .authorities(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + otherTenant + "/sso/connection")
                        .with(oidcLogin().clientRegistration(registration)
                                .authorities(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void anAuthenticatedSamlSessionReachesItsOwnTenantButNotAnother() throws Exception {
        String ownTenant = "sso-flow-saml-own";
        String otherTenant = "sso-flow-saml-other";
        connectSaml(ownTenant, "https://idp.example.com/metadata", "https://idp.example.com/sso", TEST_CERTIFICATE_PEM);
        onboardViaPlatformAdmin(otherTenant);

        mockMvc.perform(get("/api/v1/tenants/" + ownTenant + "/sso/connection")
                        .with(authentication(saml2Authentication(ownTenant))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenants/" + otherTenant + "/sso/connection")
                        .with(authentication(saml2Authentication(ownTenant))))
                .andExpect(status().isForbidden());
    }

    @Test
    void oidcSessionReportsItsTenantAndReturnsToTheConsole() throws Exception {
        String tenant = "sso-session-oidc";
        connectOidc(tenant, issuer);
        ClientRegistration registration = ClientRegistrations.fromIssuerLocation(issuer)
                .registrationId(tenant)
                .clientId("client-x")
                .clientSecret("secret-x")
                .build();

        var result = mockMvc.perform(get("/api/session")
                        .with(oidcLogin().clientRegistration(registration)
                                .authorities(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))))
                .andExpect(status().isOk())
                .andReturn();

        com.fasterxml.jackson.databind.JsonNode session =
                objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(session.path("authenticated").asBoolean()).isTrue();
        assertThat(session.path("kind").asText()).isEqualTo("workspace");
        assertThat(session.path("tenantId").asText()).isEqualTo(tenant);
    }

    @Test
    void samlSessionReportsItsTenant() throws Exception {
        String tenant = "sso-session-saml";
        connectSaml(tenant, "https://idp.example.com/metadata", "https://idp.example.com/sso", TEST_CERTIFICATE_PEM);

        var result = mockMvc.perform(get("/api/session")
                        .with(authentication(saml2Authentication(tenant))))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(objectMapper.readTree(result.getResponse().getContentAsString()).path("tenantId").asText())
                .isEqualTo(tenant);
    }

    private Saml2Authentication saml2Authentication(String relyingPartyRegistrationId) {
        DefaultSaml2AuthenticatedPrincipal principal = new DefaultSaml2AuthenticatedPrincipal(
                "user@example.com", Map.of());
        principal.setRelyingPartyRegistrationId(relyingPartyRegistrationId);
        return new Saml2Authentication(principal, "<saml-response/>", List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN")));
    }

    private void connectOidc(String tenant, String issuerUri) throws Exception {
        onboardViaPlatformAdmin(tenant);
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectSsoRequest(
                                SsoProtocol.OIDC, issuerUri, "client-x", "secret-x", null, null, null))))
                .andExpect(status().isOk());
    }

    private void connectSaml(String tenant, String entityId, String ssoUrl, String certificatePem) throws Exception {
        onboardViaPlatformAdmin(tenant);
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/sso/connection")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConnectSsoRequest(
                                SsoProtocol.SAML, null, null, null, entityId, ssoUrl, certificatePem))))
                .andExpect(status().isOk());
    }

    private void onboardViaPlatformAdmin(String tenant) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenant, "SSO Flow Co", IndustryType.RETAIL, null, null, "owner@ssoflow.example", null, null))))
                .andExpect(status().isCreated());
    }
}
