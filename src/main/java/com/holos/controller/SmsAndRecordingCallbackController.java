package com.holos.controller;

import com.holos.observability.OperationalMetrics;
import com.holos.sessions.CallRecordingService;
import com.holos.provider.sms.SmsDeliveryService;
import com.holos.provider.sms.SmsWebhookProperties;
import com.holos.voice.TelephonySignatureValidator;
import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provider callback boundary. Signature verification for the shared, multi-provider {@code
 * /sms/delivery} endpoint is a shared-secret check ({@link SmsWebhookProperties} — see its own
 * javadoc for why not a per-provider signature scheme) rather than living in each provider adapter,
 * since a delivery-status callback for any of Twilio/Exotel/Kaleyra lands on this one route.
 */
@RestController
@RequestMapping("/webhooks")
@EnableConfigurationProperties(SmsWebhookProperties.class)
public class SmsAndRecordingCallbackController {
    private final SmsDeliveryService smsDeliveries;
    private final CallRecordingService recordings;
    private final SmsWebhookProperties webhookProperties;
    private final TelephonySignatureValidator signatureValidator;
    private final OperationalMetrics operationalMetrics;

    public SmsAndRecordingCallbackController(
            SmsDeliveryService smsDeliveries,
            CallRecordingService recordings,
            SmsWebhookProperties webhookProperties,
            TelephonySignatureValidator signatureValidator,
            OperationalMetrics operationalMetrics
    ) {
        this.smsDeliveries = smsDeliveries;
        this.recordings = recordings;
        this.webhookProperties = webhookProperties;
        this.signatureValidator = signatureValidator;
        this.operationalMetrics = operationalMetrics;
    }

    @PostMapping("/sms/delivery") public ResponseEntity<Map<String, String>> smsDelivery(@RequestParam String provider, @RequestParam String tenantId, @RequestParam(required = false) String deliveryId,
                                                                                          @RequestParam(required = false) String providerMessageId, @RequestParam String status,
                                                                                          @RequestParam(required = false) String errorCode, @RequestParam(required = false) String errorMessage,
                                                                                          @RequestHeader(name = "X-Webhook-Secret", required = false) String webhookSecret) {
        validateWebhookIfConfigured(webhookSecret);
        if (tenantId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenantId is required");
        }
        smsDeliveries.receipt(tenantId, deliveryId, providerMessageId, provider, status, errorCode, errorMessage);
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }

    /** See {@link SmsWebhookProperties}'s own javadoc for why this is a shared secret rather than a
     * per-provider signature scheme. */
    private void validateWebhookIfConfigured(String webhookSecret) {
        if (!webhookProperties.isValidateWebhook()) {
            return;
        }
        if (!signatureValidator.isValidSharedSecret(webhookProperties.getWebhookSecret(), webhookSecret)) {
            operationalMetrics.recordWebhookSignatureFailure("SMS");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid SMS webhook secret");
        }
    }
    @PostMapping("/recordings") public ResponseEntity<Map<String, String>> recording(@RequestBody RecordingWebhookRequest request) {
        recordings.ingest(request.tenantId(), request.sessionId(), new CallRecordingService.RecordingCallback(request.provider(), request.providerRecordingId(), request.storageUri(), request.durationSeconds(), request.consentCaptured()));
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }
    public record RecordingWebhookRequest(String tenantId, String sessionId, String provider, String providerRecordingId, String storageUri, Long durationSeconds, boolean consentCaptured) { }
}
