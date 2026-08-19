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
 * reimplementation" discipline {@code HttpTwilioOutboundCallClient}'s own test already
 * established. */
class TwilioSmsClientTest {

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
    void sendPostsToTheAccountsMessagesEndpointWithBasicAuthAndFormFields() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"SM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TwilioSmsClient client = new TwilioSmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

        client.send(new SmsMessage("acme-global", "+15550002222", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts/AC123/Messages.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get())
                .contains("To=%2B15550002222")
                .contains("From=%2B15550001111")
                .contains("Body=Your+OTP+is+123456");
    }

    @Test
    void sendThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"unregistered sender\",\"code\":30034}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TwilioSmsClient client = new TwilioSmsClient(new ObjectMapper(), resolver(), mock(UsageRecorder.class), baseUrl);

        assertThatThrownBy(() -> client.send(new SmsMessage("acme-global", "+15550002222", "Hello")))
                .isInstanceOf(SmsApiException.class)
                .hasMessageContaining("unregistered sender")
                .hasMessageContaining("30034");
    }

    @Test
    void aTenantsOwnConnectedCredentialsAreUsedInsteadOfThePlatformDefault() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"SM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("acme-own-twilio", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "acme-own-twilio", TelephonyCredentialProvider.TWILIO,
                        "ACtenantowned", "tenant-secret", null, "+15559990000", null, null, null, null,
                        TelephonyCredentialSource.TENANT_PROVIDED)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        TwilioSmsClient client = new TwilioSmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        client.send(new SmsMessage("acme-own-twilio", "+15550002222", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts/ACtenantowned/Messages.json");
        assertThat(receivedBody.get()).contains("From=%2B15559990000");
        verify(usageRecorder, never()).record(any());
    }

    @Test
    void aSendAgainstAPlatformManagedSubaccountIsMeteredBackToTheTenant() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"sid\":\"SM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("acme-subaccount", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "acme-subaccount", TelephonyCredentialProvider.TWILIO,
                        "ACsubaccount", "subaccount-secret", null, "+15559990000", null, null, null, null,
                        TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        TwilioSmsClient client = new TwilioSmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        client.send(new SmsMessage("acme-subaccount", "+15550002222", "Your OTP is 123456"));

        verify(usageRecorder).record(argThat(event ->
                event.tenantId().equals("acme-subaccount")
                        && event.component() == UsageComponent.TELEPHONY
                        && event.quantity().compareTo(java.math.BigDecimal.ONE) == 0
                        && event.unit().equals("sms")));
    }

    @Test
    void aFailedSendAgainstAPlatformManagedSubaccountIsNotMetered() throws Exception {
        // Metering only what actually happened -- a failed API call must not be billed as a
        // successful send.
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"unregistered sender\",\"code\":30034}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue("acme-subaccount-fail", TelephonyCredentialProvider.TWILIO))
                .thenReturn(Optional.of(new TenantTelephonyCredential(
                        "acme-subaccount-fail", TelephonyCredentialProvider.TWILIO,
                        "ACsubaccount", "subaccount-secret", null, "+15559990000", null, null, null, null,
                        TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT)));
        TenantTelephonyCredentialResolver resolver = new TenantTelephonyCredentialResolver(repository, properties());
        UsageRecorder usageRecorder = mock(UsageRecorder.class);
        TwilioSmsClient client = new TwilioSmsClient(new ObjectMapper(), resolver, usageRecorder, baseUrl);

        assertThatThrownBy(() -> client.send(new SmsMessage("acme-subaccount-fail", "+15550002222", "Hello")))
                .isInstanceOf(SmsApiException.class);

        verify(usageRecorder, never()).record(any());
    }

    private TenantTelephonyCredentialResolver resolver() {
        TenantTelephonyCredentialRepository repository = mock(TenantTelephonyCredentialRepository.class);
        when(repository.findByTenantIdAndProviderAndEnabledTrue(any(), any())).thenReturn(Optional.empty());
        return new TenantTelephonyCredentialResolver(repository, properties());
    }

    private AgentProperties properties() {
        AgentProperties properties = new AgentProperties();
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        twilio.setAccountSid("AC123");
        twilio.setAuthToken("secret-token");
        twilio.setFromNumber("+15550001111");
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
