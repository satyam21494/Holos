package com.bankvoiceagent.bankapi;

import com.bankvoiceagent.config.BankApiProperties;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "http")
public class BankApiHttpConfiguration {

    @Bean("bankApiRequestFactory")
    ClientHttpRequestFactory bankApiRequestFactory(
            BankApiProperties properties,
            ResourceLoader resourceLoader
    ) {
        properties.validateHttpProvider();
        HttpClient.Builder httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getHttp().getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER);

        if (properties.getTls().isMtlsEnabled()) {
            httpClient.sslContext(buildSslContext(properties.getTls(), resourceLoader));
        }

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient.build());
        requestFactory.setReadTimeout(properties.getHttp().getReadTimeout());
        return requestFactory;
    }

    @Bean("bankApiRestClient")
    RestClient bankApiRestClient(
            BankApiProperties properties,
            @Qualifier("bankApiRequestFactory") ClientHttpRequestFactory requestFactory
    ) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Bean("bankApiTokenRestClient")
    RestClient bankApiTokenRestClient(
            @Qualifier("bankApiRequestFactory") ClientHttpRequestFactory requestFactory
    ) {
        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    BankApiAccessTokenProvider bankApiAccessTokenProvider(
            @Qualifier("bankApiTokenRestClient") RestClient tokenClient,
            BankApiProperties properties
    ) {
        return new OAuth2ClientCredentialsTokenProvider(tokenClient, properties);
    }

    @Bean
    BankApiAuthenticator bankApiAuthenticator(
            BankApiProperties properties,
            BankApiAccessTokenProvider accessTokenProvider
    ) {
        return new BankApiAuthenticator(properties, accessTokenProvider);
    }

    private SSLContext buildSslContext(BankApiProperties.Tls tls, ResourceLoader resourceLoader) {
        char[] keyPassword = tls.getKeyStorePassword().toCharArray();
        char[] trustPassword = tls.getTrustStorePassword().toCharArray();
        try {
            KeyStore keyStore = loadStore(
                    resourceLoader,
                    tls.getKeyStorePath(),
                    tls.getKeyStoreType(),
                    keyPassword
            );
            KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(
                    KeyManagerFactory.getDefaultAlgorithm()
            );
            keyManagerFactory.init(keyStore, keyPassword);

            TrustManager[] trustManagers = null;
            if (tls.getTrustStorePath() != null && !tls.getTrustStorePath().isBlank()) {
                KeyStore trustStore = loadStore(
                        resourceLoader,
                        tls.getTrustStorePath(),
                        tls.getTrustStoreType(),
                        trustPassword
                );
                TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                        TrustManagerFactory.getDefaultAlgorithm()
                );
                trustManagerFactory.init(trustStore);
                trustManagers = trustManagerFactory.getTrustManagers();
            }

            SSLContext sslContext = SSLContext.getInstance("TLS");
            KeyManager[] keyManagers = keyManagerFactory.getKeyManagers();
            sslContext.init(keyManagers, trustManagers, new SecureRandom());
            return sslContext;
        } catch (Exception exception) {
            throw new BankApiException(
                    BankApiFailure.CONFIGURATION,
                    "tls",
                    null,
                    "Unable to initialize bank API mTLS configuration.",
                    exception
            );
        } finally {
            Arrays.fill(keyPassword, '\0');
            Arrays.fill(trustPassword, '\0');
        }
    }

    private KeyStore loadStore(
            ResourceLoader resourceLoader,
            String location,
            String type,
            char[] password
    ) throws Exception {
        Resource resource = resourceLoader.getResource(location);
        KeyStore keyStore = KeyStore.getInstance(type);
        try (InputStream input = resource.getInputStream()) {
            keyStore.load(input, password);
        }
        return keyStore;
    }
}
