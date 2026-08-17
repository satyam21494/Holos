package com.holos.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.holos.config.LiveKitProperties;
import com.holos.domain.CallSession;
import com.holos.observability.OperationalMetrics;
import com.holos.service.BankingVoiceAgentService;
import com.holos.voice.VoiceProvider;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

/**
 * Hand-signs each request the exact way {@code io.livekit.server.WebhookReceiver} verifies it (see
 * that class's own source: an HMAC256 JWT issued with {@code iss=<apiKey>}, carrying a
 * {@code sha256} claim equal to base64(SHA-256(raw body))) rather than mocking the receiver away —
 * this is what proves the real signature-verification path works, including against the real
 * protobuf-java version this project pins versus the newer one livekit-server's own
 * protobuf-java-util transitively expects.
 */
class LiveKitWebhookControllerTest {

    private static final String API_KEY = "test-key";
    private static final String API_SECRET = "test-secret-at-least-32-characters-long";

    @Test
    void aSipParticipantJoiningStartsARealCallSession() throws Exception {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        LiveKitWebhookController controller = newController(bankingVoiceAgentService);
        String body = """
                {"event":"participant_joined","room":{"name":"sip-room-1"},\
                "participant":{"identity":"sip_+15551234567","kind":"SIP"}}""";

        Map<String, Object> response = controller.webhook(body, sign(body));

        verify(bankingVoiceAgentService).startSession(
                "sip-room-1", "sip_+15551234567", "", VoiceProvider.LIVEKIT.name());
        assertThat(response.get("sessionStarted")).isEqualTo(true);
        assertThat(response.get("event")).isEqualTo("participant_joined");
    }

    @Test
    void aNonSipParticipantJoiningDoesNotStartASession() throws Exception {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        LiveKitWebhookController controller = newController(bankingVoiceAgentService);
        String body = """
                {"event":"participant_joined","room":{"name":"browser-room"},\
                "participant":{"identity":"browser-user","kind":"STANDARD"}}""";

        Map<String, Object> response = controller.webhook(body, sign(body));

        verify(bankingVoiceAgentService, never()).startSession(any(), any(), any(), any());
        assertThat(response.get("sessionStarted")).isEqualTo(false);
    }

    @Test
    void roomStartedAloneDoesNotStartASession() throws Exception {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        LiveKitWebhookController controller = newController(bankingVoiceAgentService);
        String body = """
                {"event":"room_started","room":{"name":"sip-room-2"}}""";

        Map<String, Object> response = controller.webhook(body, sign(body));

        verify(bankingVoiceAgentService, never()).startSession(any(), any(), any(), any());
        assertThat(response.get("sessionStarted")).isEqualTo(false);
    }

    @Test
    void aBadSignatureIsRejectedNotSilentlyTrusted() {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        LiveKitWebhookController controller = newController(bankingVoiceAgentService);
        String body = """
                {"event":"participant_joined","room":{"name":"sip-room-3"},\
                "participant":{"identity":"sip_+15559999999","kind":"SIP"}}""";

        assertThatThrownBy(() -> controller.webhook(body, "not-a-real-jwt"))
                .isInstanceOf(ResponseStatusException.class);
        verify(bankingVoiceAgentService, never()).startSession(any(), any(), any(), any());
    }

    @Test
    void aTamperedBodyFailsTheChecksumEvenWithAValidJwtStructure() throws Exception {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        LiveKitWebhookController controller = newController(bankingVoiceAgentService);
        String signedBody = """
                {"event":"participant_joined","room":{"name":"sip-room-4"},\
                "participant":{"identity":"sip_+15550000000","kind":"SIP"}}""";
        String tamperedBody = signedBody.replace("sip-room-4", "sip-room-9");

        assertThatThrownBy(() -> controller.webhook(tamperedBody, sign(signedBody)))
                .isInstanceOf(ResponseStatusException.class);
        verify(bankingVoiceAgentService, never()).startSession(any(), any(), any(), any());
    }

    private static LiveKitWebhookController newController(BankingVoiceAgentService bankingVoiceAgentService) {
        LiveKitProperties properties = new LiveKitProperties();
        properties.setApiKey(API_KEY);
        properties.setApiSecret(API_SECRET);
        return new LiveKitWebhookController(bankingVoiceAgentService, mock(OperationalMetrics.class), properties);
    }

    /** Mirrors WebhookReceiver.receive's own verification exactly: HMAC256 JWT, iss=apiKey, a
     * sha256 claim equal to base64(SHA-256(body)). */
    private static String sign(String body) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String hash = Base64.getEncoder().encodeToString(digest.digest(body.getBytes(StandardCharsets.UTF_8)));
        return JWT.create()
                .withIssuer(API_KEY)
                .withClaim("sha256", hash)
                .sign(Algorithm.HMAC256(API_SECRET));
    }
}
