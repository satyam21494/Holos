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

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline {@code HttpExotelPhoneNumberClient}'s own test already
 * established. */
class ExotelSmsClientTest {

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
        ExotelSmsClient client = new ExotelSmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

        client.send(new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/v1/Accounts/EX123/Sms/send.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get())
                .contains("From=EXOTEL")
                .contains("To=%2B919000000000")
                .contains("Body=Your+OTP+is+123456")
                .doesNotContain("DltEntityId");
    }

    @Test
    void sendIncludesDltFieldsOnlyWhenBothAreConfigured() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        AgentProperties properties = properties();
        properties.getVoice().getExotel().setSmsDltEntityId("dlt-entity-1");
        properties.getVoice().getExotel().setSmsDltTemplateId("dlt-template-1");
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue(any(), any())).thenReturn(Optional.empty());
        ExotelSmsClient client = new ExotelSmsClient(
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
        ExotelSmsClient client = new ExotelSmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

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
        when(repository.findByTenantIdAndProviderAndEnabledTrue("torrent-power-own-exotel", TelephonyCredentialProvider.EXOTEL))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "torrent-power-own-exotel", TelephonyCredentialProvider.EXOTEL,
                        "EXtenantowned", "tenant-token", "tenant-key", null, "api.in.exotel.com",
                        "TENANTID", null, null, com.holos.provider.telephony.TelephonyCredentialSource.TENANT_PROVIDED)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        ExotelSmsClient client = new ExotelSmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        client.send(new SmsMessage("torrent-power-own-exotel", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/v1/Accounts/EXtenantowned/Sms/send.json");
        assertThat(receivedBody.get()).contains("From=TENANTID");
        verify(usageRecorder, never()).record(any());
    }

    @Test
    void aSendAgainstAPlatformManagedExotelCredentialIsMeteredBackToTheTenant() throws Exception {
        // The India equivalent of a Twilio Subaccount: the platform's own Exotel account, but the
        // tenant's own DLT-registered sender id (see TenantDltRegistrationService) -- Holos pays
        // Exotel for this account either way, so usage must be metered the same way.
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("acme-dlt-tenant", TelephonyCredentialProvider.EXOTEL))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "acme-dlt-tenant", TelephonyCredentialProvider.EXOTEL,
                        "EXplatform", "platform-token", "platform-key", null, "api.in.exotel.com",
                        "ACMEBRAND", "entity-1", "template-1", TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        ExotelSmsClient client = new ExotelSmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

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
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        exotel.setApiKey("key123");
        exotel.setApiToken("token123");
        exotel.setAccountSid("EX123");
        exotel.setSmsSenderId("EXOTEL");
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
