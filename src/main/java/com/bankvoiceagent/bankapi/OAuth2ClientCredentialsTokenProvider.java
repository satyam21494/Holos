package com.bankvoiceagent.bankapi;

import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

public class OAuth2ClientCredentialsTokenProvider implements BankApiAccessTokenProvider {

    private static final long DEFAULT_EXPIRES_IN_SECONDS = 300;
    private static final long EXPIRY_SAFETY_WINDOW_SECONDS = 30;

    private final RestClient tokenClient;
    private final BankApiProperties properties;
    private final Clock clock;
    private final Object monitor = new Object();
    private volatile CachedToken cachedToken;

    public OAuth2ClientCredentialsTokenProvider(RestClient tokenClient, BankApiProperties properties) {
        this(tokenClient, properties, Clock.systemUTC());
    }

    OAuth2ClientCredentialsTokenProvider(
            RestClient tokenClient,
            BankApiProperties properties,
            Clock clock
    ) {
        this.tokenClient = tokenClient;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public String getAccessToken() {
        CachedToken current = cachedToken;
        if (current != null && current.validAt(clock.instant())) {
            return current.value();
        }

        synchronized (monitor) {
            current = cachedToken;
            if (current != null && current.validAt(clock.instant())) {
                return current.value();
            }
            cachedToken = requestToken();
            return cachedToken.value();
        }
    }

    @Override
    public void invalidate() {
        cachedToken = null;
    }

    private CachedToken requestToken() {
        BankApiProperties.OAuth2 oauth2 = properties.getAuth().getOauth2();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        addIfPresent(form, "scope", oauth2.getScope());
        addIfPresent(form, "audience", oauth2.getAudience());

        RestClient.RequestBodySpec request = tokenClient.post()
                .uri(oauth2.getTokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON);

        if ("basic".equalsIgnoreCase(oauth2.getClientAuthenticationMethod())) {
            request.headers(headers -> headers.setBasicAuth(oauth2.getClientId(), oauth2.getClientSecret()));
        } else {
            form.add("client_id", oauth2.getClientId());
            form.add("client_secret", oauth2.getClientSecret());
        }

        try {
            TokenResponse response = request.body(form).retrieve().body(TokenResponse.class);
            if (response == null || response.accessToken() == null || response.accessToken().isBlank()) {
                throw new BankApiException(
                        BankApiFailure.AUTHENTICATION,
                        "oauth_token",
                        "Bank OAuth server returned no access token."
                );
            }
            if (response.tokenType() != null
                    && !response.tokenType().isBlank()
                    && !"bearer".equals(response.tokenType().toLowerCase(Locale.ROOT))) {
                throw new BankApiException(
                        BankApiFailure.AUTHENTICATION,
                        "oauth_token",
                        "Bank OAuth server returned an unsupported token type."
                );
            }

            long expiresIn = response.expiresIn() == null
                    ? DEFAULT_EXPIRES_IN_SECONDS
                    : Math.max(response.expiresIn(), 1);
            long safetyWindow = Math.min(EXPIRY_SAFETY_WINDOW_SECONDS, Math.max(1, expiresIn / 5));
            return new CachedToken(
                    response.accessToken(),
                    clock.instant().plusSeconds(Math.max(1, expiresIn - safetyWindow))
            );
        } catch (RestClientResponseException exception) {
            throw new BankApiException(
                    BankApiFailure.AUTHENTICATION,
                    "oauth_token",
                    exception.getStatusCode().value(),
                    "Unable to authenticate with the bank API.",
                    exception
            );
        } catch (RestClientException exception) {
            throw new BankApiException(
                    BankApiFailure.AUTHENTICATION,
                    "oauth_token",
                    null,
                    "Unable to reach the bank OAuth server.",
                    exception
            );
        }
    }

    private void addIfPresent(MultiValueMap<String, String> form, String name, String value) {
        if (value != null && !value.isBlank()) {
            form.add(name, value);
        }
    }

    private record CachedToken(String value, Instant usableUntil) {
        private boolean validAt(Instant instant) {
            return instant.isBefore(usableUntil);
        }
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") Long expiresIn
    ) {
    }
}
