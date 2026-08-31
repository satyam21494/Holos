package com.holos.provider.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageRecorder;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import com.holos.provider.telephony.TelephonyCredentialSource;
import com.holos.provider.telephony.TenantTelephonyCredential;
import com.holos.provider.telephony.TenantTelephonyCredentialRepository;
import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock -- the same discipline
 * {@code ExotelSmsClientTest} already established, since this client is scaffolded to the same
 * placeholder wire shape. */
class HolosGatewaySmsClientTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendPostsToTheAccountsSmsSendEndpointWithBasicAuthAndFormFields() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = ("{\"SMSMessage\":{\"Sid\":\"sm123\",\"Status\":\"queued\"}}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

        client.send(new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/v1/accounts/HG123/sms/send.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get())
                .contains("From=HOLOS")
                .contains("To=%2B919000000000")
                .contains("Body=Your+OTP+is+123456")
                .doesNotContain("DltEntityId");
    }

    @Test
    void sendIncludesDltEntityIdIndependentlyOfDltTemplateId() throws Exception {
        // Unlike ExotelSmsClient's paired guard, DltEntityId is required per India's DLT rules
        // regardless of whether a template id happens to be configured -- this must never be
        // silently dropped just because DltTemplateId is unset.
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        AgentProperties properties = properties();
        properties.getVoice().getHolosGateway().setSmsDltEntityId("dlt-entity-1");
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue(any(), any())).thenReturn(Optional.empty());
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(
                new ObjectMapper(), new TenantTelephonyCredentialResolver(repository, properties),
                mock(UsageRecorder.class), baseUrl);

        client.send(new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedBody.get())
                .contains("DltEntityId=dlt-entity-1")
                .doesNotContain("DltTemplateId");
    }

    @Test
    void sendIncludesBothDltFieldsWhenBothAreConfigured() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        AgentProperties properties = properties();
        properties.getVoice().getHolosGateway().setSmsDltEntityId("dlt-entity-1");
        properties.getVoice().getHolosGateway().setSmsDltTemplateId("dlt-template-1");
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue(any(), any())).thenReturn(Optional.empty());
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(
                new ObjectMapper(), new TenantTelephonyCredentialResolver(repository, properties),
                mock(UsageRecorder.class), baseUrl);

        client.send(new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedBody.get())
                .contains("DltEntityId=dlt-entity-1")
                .contains("DltTemplateId=dlt-template-1");
    }

    @Test
    void sendThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"RestException\":{\"Message\":\"invalid sender id\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

        assertThatThrownBy(() -> client.send(new SmsMessage("torrent-power", "+919000000000", "Hello")))
                .isInstanceOf(SmsApiException.class)
                .hasMessageContaining("invalid sender id");
    }

    @Test
    void aTenantsOwnConnectedCredentialsAreUsedInsteadOfThePlatformDefault() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = ("{\"SMSMessage\":{\"Sid\":\"sm123\",\"Status\":\"queued\"}}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("torrent-power-own-gateway", TelephonyCredentialProvider.HOLOS_GATEWAY))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "torrent-power-own-gateway", TelephonyCredentialProvider.HOLOS_GATEWAY,
                        "HGtenantowned", "tenant-token", "tenant-key", null, "sms-gateway.holos.internal",
                        "TENANTID", null, null, TelephonyCredentialSource.TENANT_PROVIDED)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        client.send(new SmsMessage("torrent-power-own-gateway", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/v1/accounts/HGtenantowned/sms/send.json");
        assertThat(receivedBody.get()).contains("From=TENANTID");
        verify(usageRecorder, never()).record(any());
    }

    @Test
    void aSendAgainstAPlatformManagedGatewayCredentialIsMeteredBackToTheTenant() throws Exception {
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("acme-dlt-tenant", TelephonyCredentialProvider.HOLOS_GATEWAY))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "acme-dlt-tenant", TelephonyCredentialProvider.HOLOS_GATEWAY,
                        "HGplatform", "platform-token", "platform-key", null, "sms-gateway.holos.internal",
                        "ACMEBRAND", "entity-1", "template-1", TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        HolosGatewaySmsClient client = new HolosGatewaySmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        client.send(new SmsMessage("acme-dlt-tenant", "+919000000000", "Your OTP is 123456"));

        verify(usageRecorder).record(argThat(event ->
                event.tenantId().equals("acme-dlt-tenant")
                        && event.component() == UsageComponent.TELEPHONY
                        && event.quantity().compareTo(java.math.BigDecimal.ONE) == 0
                        && event.unit().equals("sms")));
    }

    private TenantTelephonyCredentialResolver resolver() {
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue(any(), any())).thenReturn(Optional.empty());
        return new TenantTelephonyCredentialResolver(repository, properties());
    }

    private AgentProperties properties() {
        AgentProperties properties = new AgentProperties();
        AgentProperties.HolosGateway gateway = properties.getVoice().getHolosGateway();
        gateway.setApiKey("key123");
        gateway.setApiToken("token123");
        gateway.setAccountId("HG123");
        gateway.setSmsSenderId("HOLOS");
        return properties;
    }

    private void resolveBaseUrl() {
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
