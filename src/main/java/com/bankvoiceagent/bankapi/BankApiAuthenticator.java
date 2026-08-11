package com.bankvoiceagent.bankapi;

import com.bankvoiceagent.config.BankApiProperties;
import java.util.Locale;
import org.springframework.http.HttpHeaders;

public class BankApiAuthenticator {

    private final BankApiProperties properties;
    private final BankApiAccessTokenProvider accessTokenProvider;

    public BankApiAuthenticator(
            BankApiProperties properties,
            BankApiAccessTokenProvider accessTokenProvider
    ) {
        this.properties = properties;
        this.accessTokenProvider = accessTokenProvider;
    }

    public void apply(HttpHeaders headers) {
        BankApiProperties.Auth auth = properties.getAuth();
        if (auth.getApiKey() != null && !auth.getApiKey().isBlank()) {
            headers.set(auth.getApiKeyHeader(), auth.getApiKey());
        }

        switch (auth.getType().toLowerCase(Locale.ROOT)) {
            case "none" -> {
            }
            case "bearer" -> headers.setBearerAuth(auth.getBearerToken());
            case "oauth2" -> headers.setBearerAuth(accessTokenProvider.getAccessToken());
            default -> throw new BankApiException(
                    BankApiFailure.CONFIGURATION,
                    "authentication",
                    "Unsupported bank API authentication type."
            );
        }
    }

    public boolean usesOAuth2() {
        return "oauth2".equalsIgnoreCase(properties.getAuth().getType());
    }

    public void invalidateAccessToken() {
        accessTokenProvider.invalidate();
    }
}
