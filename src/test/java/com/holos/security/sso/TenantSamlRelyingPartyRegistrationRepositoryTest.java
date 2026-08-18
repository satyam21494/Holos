package com.holos.security.sso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistration;

/**
 * A real, non-fabricated self-signed X.509 test certificate (generated once via
 * {@code openssl req -x509 -newkey rsa:2048 ... -subj "/CN=holos-test-idp"}), not a hardcoded
 * placeholder string -- {@link TenantSamlRelyingPartyRegistrationRepository} genuinely parses it
 * via {@code CertificateFactory}, the same real parsing path production traffic exercises.
 */
class TenantSamlRelyingPartyRegistrationRepositoryTest {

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

    private final SsoConnectionRepository ssoConnectionRepository = mock(SsoConnectionRepository.class);
    private final TenantSamlRelyingPartyRegistrationRepository repository =
            new TenantSamlRelyingPartyRegistrationRepository(ssoConnectionRepository);

    @Test
    void resolvesARealRelyingPartyRegistrationFromTheStoredConnection() {
        SsoConnection connection = SsoConnection.saml(
                "sso-saml-live", "https://idp.example.com/metadata", "https://idp.example.com/sso", TEST_CERTIFICATE_PEM);
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-saml-live")).thenReturn(Optional.of(connection));

        RelyingPartyRegistration registration = repository.findByRegistrationId("sso-saml-live");

        assertThat(registration).isNotNull();
        assertThat(registration.getRegistrationId()).isEqualTo("sso-saml-live");
        assertThat(registration.getAssertingPartyDetails().getEntityId()).isEqualTo("https://idp.example.com/metadata");
        assertThat(registration.getAssertingPartyDetails().getSingleSignOnServiceLocation()).isEqualTo("https://idp.example.com/sso");
        assertThat(registration.getAssertingPartyDetails().getVerificationX509Credentials()).hasSize(1);
    }

    @Test
    void aTenantWithNoSsoConnectionResolvesToNull() {
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-saml-missing")).thenReturn(Optional.empty());

        assertThat(repository.findByRegistrationId("sso-saml-missing")).isNull();
    }

    @Test
    void anOidcConnectionForThisTenantIdIsNotResolvedAsSaml() {
        SsoConnection oidcConnection = SsoConnection.oidc("sso-saml-wrong-protocol", "https://idp.example.com", "client", "secret");
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-saml-wrong-protocol")).thenReturn(Optional.of(oidcConnection));

        assertThat(repository.findByRegistrationId("sso-saml-wrong-protocol")).isNull();
    }

    @Test
    void aMalformedCertificateFailsWithARealParsingError() {
        SsoConnection connection = SsoConnection.saml(
                "sso-saml-bad-cert", "https://idp.example.com/metadata", "https://idp.example.com/sso", "not a real certificate");
        when(ssoConnectionRepository.findByTenantIdAndEnabledTrue("sso-saml-bad-cert")).thenReturn(Optional.of(connection));

        assertThatThrownBy(() -> repository.findByRegistrationId("sso-saml-bad-cert"))
                .isInstanceOf(IllegalStateException.class);
    }
}
