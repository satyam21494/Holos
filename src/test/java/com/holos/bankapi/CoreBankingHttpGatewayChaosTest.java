package com.holos.bankapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.balance.AccountBalance;
import com.holos.balance.HttpBankAccountClient;
import com.holos.config.BankApiProperties;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * F5 (docs/production-launch-roadmap.md): a real local {@code HttpServer} that genuinely returns
 * 500/429 or genuinely hangs past the configured read-timeout -- not a mocked exception, not
 * {@code MockRestServiceServer} (which can fake a status code but can't fake a real network
 * timeout). This is what actually happens to a mid-call balance/card-block/loan lookup when the
 * bank's own API is down or slow, and proves two things {@code BankApiHttpClientsTest}'s existing
 * {@code retriesTransientBankFailure} test doesn't: the real request-factory-level timeout path
 * ({@code ResourceAccessException}, not {@code RestClientResponseException}), and the exact
 * number of real HTTP attempts the client makes before giving up, not just the final outcome.
 *
 * <p>What happens next, mid-call, when this exception reaches the agent is a separate, already-
 * covered concern -- {@code BankingVoiceAgentServiceTest#escalatesWhenCoreBankingServiceIsUnavailable}
 * proves a {@link BankApiException} triggers a graceful human-escalation turn rather than crashing
 * the session. Together the two tests form one real chain: real HTTP failure -&gt; correctly-typed
 * exception (here) -&gt; graceful mid-call degradation (there) -- deliberately not one giant
 * integration test wiring the whole pipeline, the same unit-boundary discipline this codebase
 * already uses everywhere else.
 */
class CoreBankingHttpGatewayChaosTest {

    private HttpServer server;
    private AtomicInteger requestCount;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        // HttpServer.create's default executor handles one request at a time on a single thread.
        // The hang test's handler deliberately sleeps inside that thread -- without a real
        // concurrent executor here, a client-side retry's second connection can't even be
        // dispatched until the first (still-sleeping) handler finishes, undercounting real
        // requests. A real production server obviously handles concurrent connections; this
        // matches that rather than adding an artificial single-threaded bottleneck the code under
        // test was never meant to hit.
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        requestCount = new AtomicInteger(0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void exhaustsRetriesThenFailsAsUnavailableOnAPermanent500() {
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 500, "{}");
        });
        server.start();
        HttpBankAccountClient client = client(3);

        assertThatThrownBy(() -> client.getBalance("cust_1001", "SAVINGS"))
                .isInstanceOfSatisfying(BankApiException.class, exception ->
                        assertThat(exception.getFailure()).isEqualTo(BankApiFailure.UNAVAILABLE));
        // The real server actually received one request per configured attempt, not fewer (a
        // retry loop that gives up early) and not more (one that keeps going past maxAttempts).
        assertThat(requestCount.get()).isEqualTo(3);
    }

    @Test
    void recoversViaARealRetryAgainstARealServerThatFailsThenSucceeds() {
        server.createContext("/", exchange -> {
            int attempt = requestCount.incrementAndGet();
            if (attempt < 3) {
                respond(exchange, 503, "{}");
                return;
            }
            respond(exchange, 200, """
                    {
                      "maskedAccountNumber": "****6789",
                      "availableBalance": 250.00,
                      "ledgerBalance": 250.00,
                      "currency": "INR"
                    }
                    """);
        });
        server.start();
        HttpBankAccountClient client = client(3);

        AccountBalance balance = client.getBalance("cust_1001", "SAVINGS");

        assertThat(balance.availableBalance()).isEqualByComparingTo("250.00");
        assertThat(requestCount.get()).isEqualTo(3);
    }

    @Test
    void exhaustsRetriesThenFailsAsRateLimitedOnAPermanent429() {
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 429, "{}");
        });
        server.start();
        HttpBankAccountClient client = client(2);

        assertThatThrownBy(() -> client.getBalance("cust_1001", "SAVINGS"))
                .isInstanceOfSatisfying(BankApiException.class, exception ->
                        assertThat(exception.getFailure()).isEqualTo(BankApiFailure.RATE_LIMITED));
        assertThat(requestCount.get()).isEqualTo(2);
    }

    /**
     * A real network-level timeout, not a fake status code: the server accepts the connection and
     * then genuinely never writes a response within the configured read-timeout, forcing the JDK
     * HTTP client to time the request out on its own -- the one failure mode
     * {@code MockRestServiceServer}-based tests structurally cannot exercise.
     */
    @Test
    void exhaustsRetriesThenFailsAsTimeoutWhenTheProviderGenuinelyHangs() {
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            try {
                // Longer than the client's own read-timeout (see client(...) below) on every
                // attempt, so every retry also genuinely times out rather than eventually
                // racing a slow-but-real response.
                Thread.sleep(600);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            respond(exchange, 200, "{}");
        });
        server.start();
        HttpBankAccountClient client = client(2);

        assertThatThrownBy(() -> client.getBalance("cust_1001", "SAVINGS"))
                .isInstanceOfSatisfying(BankApiException.class, exception ->
                        assertThat(exception.getFailure()).isEqualTo(BankApiFailure.TIMEOUT));
        assertThat(requestCount.get()).isEqualTo(2);
    }

    /** Builds a real {@link HttpBankAccountClient} wired the same way
     * {@code BankApiHttpConfiguration} wires the real Spring bean -- a real
     * {@link JdkClientHttpRequestFactory} with real, short connect/read timeouts, not Spring's
     * unbounded default, so a genuinely hanging server actually times out inside a fast test. */
    private HttpBankAccountClient client(int maxAttempts) {
        BankApiProperties properties = new BankApiProperties();
        properties.setProvider("http");
        properties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
        properties.getHttp().setMaxAttempts(maxAttempts);
        properties.getHttp().setRetryBackoff(Duration.ZERO);
        properties.getHttp().setConnectTimeout(Duration.ofMillis(300));
        properties.getHttp().setReadTimeout(Duration.ofMillis(300));

        HttpClient.Builder httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getHttp().getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER);
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient.build());
        requestFactory.setReadTimeout(properties.getHttp().getReadTimeout());
        ClientHttpRequestFactory factory = requestFactory;

        RestClient restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
        BankApiAuthenticator authenticator = new BankApiAuthenticator(properties, new NoOpTokenProvider());
        CoreBankingHttpGateway gateway = new CoreBankingHttpGateway(
                restClient,
                authenticator,
                properties,
                new SimpleMeterRegistry()
        );
        return new HttpBankAccountClient(gateway, properties);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static class NoOpTokenProvider implements BankApiAccessTokenProvider {
        @Override
        public String getAccessToken() {
            return "";
        }

        @Override
        public void invalidate() {
        }
    }
}
