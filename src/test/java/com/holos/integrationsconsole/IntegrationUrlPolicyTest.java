package com.holos.integrationsconsole;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class IntegrationUrlPolicyTest {
    private final IntegrationUrlPolicy policy = new IntegrationUrlPolicy();
    @Test void rejectsForeignHostsCredentialsPortsAndPaths() {
        for (String domain : java.util.List.of("https://attacker.example", "https://my.salesforce.com.attacker.example",
                "http://tenant.my.salesforce.com", "https://token@tenant.my.salesforce.com", "https://tenant.my.salesforce.com:8443",
                "https://tenant.my.salesforce.com/proxy", "https://tenant.my.salesforce.com?redirect=x")) {
            assertThatThrownBy(() -> policy.baseUrl("SALESFORCE", domain)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(policy.baseUrl("SALESFORCE", "https://tenant.my.salesforce.com/")).isEqualTo("https://tenant.my.salesforce.com");
        assertThat(policy.baseUrl("HUBSPOT", null)).isEqualTo("https://api.hubapi.com");
    }
    @Test void rejectsPrivateLiteralAddressesWithoutExternalNetwork() {
        assertThatThrownBy(() -> policy.validatePublic("https://127.0.0.1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> policy.validatePublic("https://169.254.169.254")).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void pkceUsesRfc7636S256Vector() {
        assertThat(IntegrationOAuthService.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
                .isEqualTo("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM");
    }
}
