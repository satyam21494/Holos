package com.holos.controller;

import com.holos.sessions.CallRecordingService;
import com.holos.provider.sms.SmsDeliveryService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Provider callback boundary. Signature verification stays in the configured provider adapter. */
@RestController
@RequestMapping("/webhooks")
public class SmsAndRecordingCallbackController {
    private final SmsDeliveryService smsDeliveries;
    private final CallRecordingService recordings;
    public SmsAndRecordingCallbackController(SmsDeliveryService smsDeliveries, CallRecordingService recordings) { this.smsDeliveries = smsDeliveries; this.recordings = recordings; }
    @PostMapping("/sms/delivery") public ResponseEntity<Map<String, String>> smsDelivery(@RequestParam String provider, @RequestParam(required = false) String tenantId, @RequestParam(required = false) String deliveryId,
                                                                                          @RequestParam(required = false) String providerMessageId, @RequestParam String status,
                                                                                          @RequestParam(required = false) String errorCode, @RequestParam(required = false) String errorMessage) {
        smsDeliveries.receipt(tenantId, deliveryId, providerMessageId, provider, status, errorCode, errorMessage);
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }
    @PostMapping("/recordings") public ResponseEntity<Map<String, String>> recording(@RequestBody RecordingWebhookRequest request) {
        recordings.ingest(request.tenantId(), request.sessionId(), new CallRecordingService.RecordingCallback(request.provider(), request.providerRecordingId(), request.storageUri(), request.durationSeconds(), request.consentCaptured()));
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }
    public record RecordingWebhookRequest(String tenantId, String sessionId, String provider, String providerRecordingId, String storageUri, Long durationSeconds, boolean consentCaptured) { }
}
