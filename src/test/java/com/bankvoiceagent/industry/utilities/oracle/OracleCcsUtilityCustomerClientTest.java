package com.bankvoiceagent.industry.utilities.oracle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bankvoiceagent.industry.utilities.MeterReading;
import com.bankvoiceagent.industry.utilities.UtilityAccount;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Exercises the adapter over real HTTP against a local stub, so the request it builds and the
 * responses it tolerates are actually verified rather than assumed.
 *
 * <p>Response bodies here are fixtures shaped to the adapter's configured field mappings, not
 * captured from a live Oracle instance — Oracle publishes the endpoint paths but not the schemas.
 * They therefore prove the adapter's behaviour and its degradation, not that the default mappings
 * match any particular deployment. Those must be confirmed against a real instance.
 */
class OracleCcsUtilityCustomerClientTest {

    private HttpServer server;
    private OracleCcsProperties properties;
    private OracleCcsUtilityCustomerClient client;
    private final AtomicReference<String> lastAuthHeader = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void startStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        properties = new OracleCcsProperties();
        properties.setAccessToken("test-token");
        client = new OracleCcsUtilityCustomerClient(properties, new ObjectMapper(), HttpClient.newHttpClient());
    }

    @AfterEach
    void stopStub() {
        server.stop(0);
    }

    @Test
    void readsAnAccountFromTheDocumentedAccountsPath() {
        AtomicReference<String> requestedPath = new AtomicReference<>();
        stub("/spl/rest/apis/customer/v-model/accounts/", 200, """
                {"accountId":"ACC-1","accountNumber":"900012345678",
                 "servicePointId":"SP-9","meterId":"MTR-7","accountStatus":"ACTIVE"}
                """, requestedPath);

        Optional<UtilityAccount> account = client.findAccount("metro-power", "ACC-1");

        assertThat(account).isPresent();
        assertThat(requestedPath.get()).isEqualTo("/spl/rest/apis/customer/v-model/accounts/ACC-1");
        assertThat(account.get().meterId()).isEqualTo("MTR-7");
        assertThat(account.get().serviceAddressReference()).isEqualTo("SP-9");
        assertThat(account.get().active()).isTrue();
    }

    @Test
    void masksTheAccountNumberItReturns() {
        stub("/spl/rest/apis/customer/v-model/accounts/", 200,
                "{\"accountNumber\":\"900012345678\",\"accountStatus\":\"ACTIVE\"}", new AtomicReference<>());

        UtilityAccount account = client.findAccount("metro-power", "ACC-1").orElseThrow();

        assertThat(account.accountNumberMasked()).isEqualTo("****5678")
                .doesNotContain("900012345678");
    }

    @Test
    void sendsTheBearerToken() {
        stub("/spl/rest/apis/customer/v-model/accounts/", 200, "{}", new AtomicReference<>());

        client.findAccount("metro-power", "ACC-1");

        assertThat(lastAuthHeader.get()).isEqualTo("Bearer test-token");
    }

    @Test
    void anUnknownAccountIsAbsentRatherThanAnError() {
        stub("/spl/rest/apis/customer/v-model/accounts/", 404, "{}", new AtomicReference<>());

        assertThat(client.findAccount("metro-power", "MISSING")).isEmpty();
    }

    @Test
    void aReadFailureDegradesSoTheCallCanContinue() {
        // The workflow above has a handoff path; a 500 must not take the call down.
        stub("/spl/rest/apis/customer/v-model/accounts/", 500, "{}", new AtomicReference<>());

        assertThat(client.findAccount("metro-power", "ACC-1")).isEmpty();
    }

    @Test
    void anUnparseableReadingIsAbsentRatherThanZero() {
        // A reading silently read as zero would produce a wrong bill.
        stub("/ouaf/rest/apis/meter/usage/usageTransactions/", 200,
                "{\"measuredQuantity\":\"not-a-number\"}", new AtomicReference<>());

        assertThat(client.lastReading("metro-power", "MTR-7")).isEmpty();
    }

    @Test
    void readsTheLastReadingWhenPresent() {
        stub("/ouaf/rest/apis/meter/usage/usageTransactions/", 200,
                "{\"measuredQuantity\":\"48250\",\"measurementDateTime\":\"2026-07-01T00:00:00Z\"}",
                new AtomicReference<>());

        Optional<MeterReading> reading = client.lastReading("metro-power", "MTR-7");

        assertThat(reading).isPresent();
        assertThat(reading.get().value()).isEqualTo(48250L);
        assertThat(reading.get().readOn().toString()).isEqualTo("2026-07-01");
    }

    @Test
    void submitsAReadingAndReturnsTheProviderReference() {
        stub("/ouaf/rest/apis/meter/usage/usageTransactions/", 200,
                "{\"usageTransactionId\":\"UT-321\"}", new AtomicReference<>());

        String reference = client.submitReading("metro-power", "MTR-7", 48900L);

        assertThat(reference).isEqualTo("UT-321");
        assertThat(lastBody.get()).contains("48900").contains("MTR-7");
    }

    @Test
    void aFailedSubmissionIsSurfacedRatherThanSwallowed() {
        // Losing a submitted reading silently is worse than telling the customer it failed.
        stub("/ouaf/rest/apis/meter/usage/usageTransactions/", 500, "{}", new AtomicReference<>());

        assertThatThrownBy(() -> client.submitReading("metro-power", "MTR-7", 48900L))
                .isInstanceOf(OracleCcsException.class)
                .hasMessageContaining("did not accept");
    }

    @Test
    void aSubmissionWithNoReferenceIsTreatedAsFailure() {
        stub("/ouaf/rest/apis/meter/usage/usageTransactions/", 200, "{}", new AtomicReference<>());

        assertThatThrownBy(() -> client.submitReading("metro-power", "MTR-7", 48900L))
                .isInstanceOf(OracleCcsException.class)
                .hasMessageContaining("no reference");
    }

    @Test
    void fieldMappingsAreConfigurableForInstancesThatDifferFromTheDefaults() {
        properties.getFields().setMeterId("/customFields/meter");
        stub("/spl/rest/apis/customer/v-model/accounts/", 200,
                "{\"customFields\":{\"meter\":\"MTR-CUSTOM\"},\"accountStatus\":\"ACTIVE\"}",
                new AtomicReference<>());

        assertThat(client.findAccount("metro-power", "ACC-1").orElseThrow().meterId())
                .isEqualTo("MTR-CUSTOM");
    }

    private void stub(String context, int status, String body, AtomicReference<String> requestedPath) {
        server.createContext(context, exchange -> {
            requestedPath.set(exchange.getRequestURI().getPath());
            lastAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        properties.setBaseUrl("http://localhost:" + server.getAddress().getPort());
    }
}
