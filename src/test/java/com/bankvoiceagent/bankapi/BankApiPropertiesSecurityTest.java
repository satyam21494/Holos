package com.bankvoiceagent.bankapi;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bankvoiceagent.config.BankApiProperties;
import org.junit.jupiter.api.Test;

class BankApiPropertiesSecurityTest {

    @Test
    void requiresHttpsAndIciciApiKeyHeader() {
        BankApiProperties properties = iciciProperties("http://icici.example", "X-API-Key");

        assertThatThrownBy(properties::validateHttpProvider)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("HTTPS");
    }

    @Test
    void rejectsAValidHttpsUrlWithTheWrongIciciHeader() {
        BankApiProperties properties = iciciProperties("https://icici.example", "X-API-Key");

        assertThatThrownBy(properties::validateHttpProvider)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BANK_API_API_KEY_HEADER")
                .hasMessageContaining("apikey");
    }

    @Test
    void acceptsIciciHttpsAndApikeyConfiguration() {
        BankApiProperties properties = iciciProperties("https://icici.example", "apikey");

        properties.validateHttpProvider();
    }

    private static BankApiProperties iciciProperties(String baseUrl, String apiKeyHeader) {
        BankApiProperties properties = new BankApiProperties();
        properties.setProvider("http");
        properties.setVendor("icici");
        properties.setBaseUrl(baseUrl);
        properties.getAuth().setApiKey("test-only");
        properties.getAuth().setApiKeyHeader(apiKeyHeader);
        return properties;
    }
}
