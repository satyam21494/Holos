package com.holos.provider.whatsapp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WhatsAppDeliveryService {
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{([a-zA-Z0-9_.-]+)}}");
    private final WhatsAppDeliveryRepository deliveries;
    private final WhatsAppTemplateRepository templates;
    private final WhatsAppProviderPort provider;
    private final ObjectMapper mapper;
    private final EventPublisher events;

    public WhatsAppDeliveryService(WhatsAppDeliveryRepository deliveries, WhatsAppTemplateRepository templates,
                                   WhatsAppProviderPort provider, ObjectMapper mapper, EventPublisher events) {
        this.deliveries = deliveries; this.templates = templates; this.provider = provider; this.mapper = mapper; this.events = events;
    }

    public List<WhatsAppDelivery> list(String tenantId) { return deliveries.findByTenantIdOrderByCreatedAtDesc(tenantId); }

    @Transactional
    public WhatsAppDelivery send(String tenantId, WhatsAppSendRequest request) {
        if (request == null || request.toPhoneNumber() == null || request.toPhoneNumber().isBlank()) {
            throw new IllegalArgumentException("toPhoneNumber is required");
        }
        WhatsAppMessageType type = request.messageType() == null ? WhatsAppMessageType.TEXT : request.messageType();
        WhatsAppTemplate template = resolveTemplate(tenantId, request, type);
        WhatsAppMessage message = buildMessage(tenantId, request, type, template);
        WhatsAppDelivery delivery = deliveries.save(new WhatsAppDelivery(tenantId,
                template == null ? null : template.getTemplateId(), request.toPhoneNumber().trim(), type, hash(message)));
        try {
            WhatsAppSendResult result = provider.sendWithResult(message);
            delivery.accepted(provider.getClass().getSimpleName(), result.providerMessageId(), normalizeStatus(result.providerStatus()));
        } catch (RuntimeException exception) {
            delivery.failed("PROVIDER_ERROR", exception.getMessage());
        }
        WhatsAppDelivery saved = deliveries.save(delivery);
        events.publish(DomainEvent.forTenant("WhatsAppDeliveryCreated", saved.getDeliveryId(), tenantId,
                Map.of("status", saved.getStatus().name(), "messageType", type.name())));
        return saved;
    }

    @Transactional
    public WhatsAppDelivery receipt(String tenantId, String deliveryId, String providerMessageId, String status,
                                    String errorCode, String errorMessage) {
        WhatsAppDelivery delivery = deliveryId == null
                ? deliveries.findFirstByTenantIdAndProviderMessageId(tenantId, providerMessageId).orElse(null)
                : deliveries.findByDeliveryIdAndTenantId(deliveryId, tenantId).orElse(null);
        if (delivery == null) return null;
        delivery.receipt(normalizeStatus(status), errorCode, errorMessage);
        WhatsAppDelivery saved = deliveries.save(delivery);
        events.publish(DomainEvent.forTenant("WhatsAppDeliveryUpdated", saved.getDeliveryId(), tenantId,
                Map.of("status", saved.getStatus().name())));
        return saved;
    }

    /**
     * {@code TEMPLATE} always requires a resolved, approved template. {@code BUTTONS}/{@code LIST}
     * requires one only when the request supplies {@code templateId}/{@code templateName} — some
     * providers (Gupshup) can send structured content ad hoc, others (Twilio) cannot and need a
     * pre-approved Content Template even inside an open session; see
     * {@code WhatsAppMessage.buttons/list}'s own javadoc for why this can't be a single blanket rule.
     * Every other type still forbids a template reference outright — it would be silently ignored,
     * which is worse than refusing it.
     */
    private WhatsAppTemplate resolveTemplate(String tenantId, WhatsAppSendRequest request, WhatsAppMessageType type) {
        boolean templateSupplied = request.templateId() != null || request.templateName() != null;
        boolean templateOptional = type == WhatsAppMessageType.BUTTONS || type == WhatsAppMessageType.LIST;
        if (templateSupplied && type != WhatsAppMessageType.TEMPLATE && !templateOptional) {
            throw new IllegalArgumentException("templateId/templateName can only be used with messageType TEMPLATE, BUTTONS, or LIST");
        }
        if (type == WhatsAppMessageType.TEMPLATE || (templateOptional && templateSupplied)) {
            WhatsAppTemplate template = request.templateId() == null || request.templateId().isBlank()
                    ? templates.findByTenantIdAndNameAndLanguage(tenantId,
                    requireText(request.templateName(), "templateName"), language(request.language())).orElseThrow(() -> new EntityNotFoundException("Unknown WhatsApp template"))
                    : templates.findByTenantIdAndTemplateId(tenantId, request.templateId()).orElseThrow(() -> new EntityNotFoundException("Unknown WhatsApp template: " + request.templateId()));
            if (template.getStatus() != WhatsAppTemplateStatus.APPROVED) throw new IllegalArgumentException("Only approved WhatsApp templates can be sent");
            return template;
        }
        if (type == WhatsAppMessageType.TEXT && !request.sessionWindowOpen()) {
            throw new IllegalArgumentException("Business-initiated WhatsApp text requires an open customer session or an approved template");
        }
        return null;
    }

    private WhatsAppMessage buildMessage(String tenantId, WhatsAppSendRequest request, WhatsAppMessageType type, WhatsAppTemplate template) {
        String body = request.body() == null ? "" : request.body().trim();
        return switch (type) {
            case TEXT -> requireBody(WhatsAppMessage.text(tenantId, request.toPhoneNumber().trim(), body));
            case TEMPLATE -> {
                Map<String, String> variables = request.variables() == null ? Map.of() : request.variables();
                String rendered = render(template.getBodyText(), variables);
                yield WhatsAppMessage.template(tenantId, request.toPhoneNumber().trim(), template.getProviderTemplateId() == null ? template.getName() : template.getProviderTemplateId(), template.getLanguage(), variables, rendered);
            }
            case MEDIA -> {
                String media = request.mediaUrl() == null || request.mediaUrl().isBlank() ? templateMedia(template) : request.mediaUrl();
                validateHttps(media, "mediaUrl");
                yield WhatsAppMessage.media(tenantId, request.toPhoneNumber().trim(), body, media, request.mediaMimeType());
            }
            case BUTTONS -> {
                List<WhatsAppButton> buttons = request.buttons() == null ? List.of() : request.buttons();
                if (buttons.isEmpty() || buttons.size() > 3) throw new IllegalArgumentException("Buttons message requires 1-3 buttons");
                yield WhatsAppMessage.buttons(tenantId, request.toPhoneNumber().trim(), requireText(body, "body"), buttons,
                        templateReference(template), request.variables() == null ? Map.of() : request.variables());
            }
            case LIST -> {
                List<WhatsAppListSection> sections = request.listSections() == null ? List.of() : request.listSections();
                if (sections.isEmpty() || sections.size() > 10) throw new IllegalArgumentException("List message requires 1-10 sections");
                yield WhatsAppMessage.list(tenantId, request.toPhoneNumber().trim(), requireText(body, "body"), sections,
                        templateReference(template), request.variables() == null ? Map.of() : request.variables());
            }
        };
    }

    private WhatsAppMessage requireBody(WhatsAppMessage message) { requireText(message.body(), "body"); return message; }
    private String templateReference(WhatsAppTemplate template) { return template == null ? null : (template.getProviderTemplateId() == null ? template.getName() : template.getProviderTemplateId()); }
    private String templateMedia(WhatsAppTemplate template) { if (template == null) throw new IllegalArgumentException("mediaUrl is required"); return template.getMediaUrl(); }
    private void validateHttps(String value, String field) { try { if (value == null || !"https".equalsIgnoreCase(URI.create(value).getScheme())) throw new IllegalArgumentException(field + " must be a valid HTTPS URL"); } catch (IllegalArgumentException exception) { throw new IllegalArgumentException(field + " must be a valid HTTPS URL"); } }
    private String requireText(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required"); return value.trim(); }
    private String language(String value) { return value == null || value.isBlank() ? "en" : value.trim().toLowerCase(Locale.ROOT); }
    private String render(String template, Map<String, String> variables) { List<String> missing = new ArrayList<>(); Matcher matcher = VARIABLE.matcher(template); StringBuffer result = new StringBuffer(); while (matcher.find()) { String value = variables.get(matcher.group(1)); if (value == null) missing.add(matcher.group(1)); matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? "" : value)); } matcher.appendTail(result); if (!missing.isEmpty()) throw new IllegalArgumentException("Missing template variables: " + String.join(", ", missing)); return result.toString(); }
    private String hash(WhatsAppMessage message) { try { String material = message.messageType() + "|" + message.templateName() + "|" + message.body() + "|" + message.mediaUrl() + "|" + mapper.writeValueAsString(message.buttons()) + "|" + mapper.writeValueAsString(message.listSections()); return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8))); } catch (Exception exception) { throw new IllegalStateException("Unable to fingerprint WhatsApp message", exception); } }
    private WhatsAppDeliveryStatus normalizeStatus(String status) { if (status == null) return WhatsAppDeliveryStatus.ACCEPTED; return switch (status.toUpperCase(Locale.ROOT)) { case "DELIVERED", "SUCCESS" -> WhatsAppDeliveryStatus.DELIVERED; case "FAILED" -> WhatsAppDeliveryStatus.FAILED; case "UNDELIVERED" -> WhatsAppDeliveryStatus.UNDELIVERED; case "BLOCKED" -> WhatsAppDeliveryStatus.BLOCKED; default -> WhatsAppDeliveryStatus.ACCEPTED; }; }
}
