package com.holos.provider.whatsapp;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/whatsapp")
public class WhatsAppController {
    private final WhatsAppTemplateService templates;
    private final WhatsAppDeliveryService deliveries;

    public WhatsAppController(WhatsAppTemplateService templates, WhatsAppDeliveryService deliveries) {
        this.templates = templates; this.deliveries = deliveries;
    }

    @GetMapping("/templates")
    public List<WhatsAppTemplate> listTemplates(@PathVariable String tenantId) { return templates.list(tenantId); }

    @PostMapping("/templates")
    @ResponseStatus(HttpStatus.CREATED)
    public WhatsAppTemplate createTemplate(@PathVariable String tenantId, @RequestBody WhatsAppTemplateRequest request) { return templates.create(tenantId, request); }

    @PutMapping("/templates/{templateId}")
    public WhatsAppTemplate updateTemplate(@PathVariable String tenantId, @PathVariable String templateId, @RequestBody WhatsAppTemplateRequest request) { return templates.update(tenantId, templateId, request); }

    @PostMapping("/templates/{templateId}/approve")
    public WhatsAppTemplate approveTemplate(@PathVariable String tenantId, @PathVariable String templateId, @RequestBody ApproveTemplateRequest request) { return templates.approve(tenantId, templateId, request.providerTemplateId()); }

    @GetMapping("/deliveries")
    public List<WhatsAppDelivery> listDeliveries(@PathVariable String tenantId) { return deliveries.list(tenantId); }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public WhatsAppDelivery send(@PathVariable String tenantId, @RequestBody WhatsAppSendRequest request) { return deliveries.send(tenantId, request); }

    @PostMapping("/webhooks/delivery")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deliveryWebhook(@PathVariable String tenantId, @RequestBody WhatsAppReceiptRequest request) {
        deliveries.receipt(tenantId, request.deliveryId(), request.providerMessageId(), request.status(), request.errorCode(), request.errorMessage());
    }

    public record ApproveTemplateRequest(String providerTemplateId) { }
    public record WhatsAppReceiptRequest(String deliveryId, String providerMessageId, String status, String errorCode, String errorMessage) { }
}
