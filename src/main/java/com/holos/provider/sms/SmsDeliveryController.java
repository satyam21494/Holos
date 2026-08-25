package com.holos.provider.sms;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/sms")
public class SmsDeliveryController {
    private final SmsDeliveryService service;
    public SmsDeliveryController(SmsDeliveryService service) { this.service = service; }
    @GetMapping("/deliveries") public List<SmsDelivery> list(@PathVariable String tenantId) { return service.list(tenantId); }
    @PostMapping("/messages") @ResponseStatus(HttpStatus.CREATED) public SmsDelivery send(@PathVariable String tenantId, @RequestBody SendSmsRequest request) {
        return service.send(tenantId, new SmsMessage(tenantId, request.toPhoneNumber(), request.body()), request.messageType(), request.campaignId());
    }
    public record SendSmsRequest(String toPhoneNumber, String body, String messageType, String campaignId) { }
}
