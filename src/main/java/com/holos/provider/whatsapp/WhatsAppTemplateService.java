package com.holos.provider.whatsapp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WhatsAppTemplateService {
    private final WhatsAppTemplateRepository templates;
    private final ObjectMapper mapper;
    private final EventPublisher events;

    public WhatsAppTemplateService(WhatsAppTemplateRepository templates, ObjectMapper mapper, EventPublisher events) {
        this.templates = templates; this.mapper = mapper; this.events = events;
    }

    public List<WhatsAppTemplate> list(String tenantId) { return templates.findByTenantIdOrderByUpdatedAtDesc(tenantId); }

    @Transactional
    public WhatsAppTemplate create(String tenantId, WhatsAppTemplateRequest request) {
        validate(request);
        String language = normalizedLanguage(request.language());
        if (templates.findByTenantIdAndNameAndLanguage(tenantId, request.name().trim(), language).isPresent()) {
            throw new IllegalArgumentException("A WhatsApp template with this name and language already exists");
        }
        WhatsAppTemplate template = templates.save(new WhatsAppTemplate(
                tenantId, request.name().trim(), language, category(request), request.headerText(),
                request.bodyText().trim(), request.footerText(), request.mediaUrl(), json(request.buttons()),
                json(request.listSections()), request.providerTemplateId()));
        events.publish(DomainEvent.forTenant("WhatsAppTemplateCreated", template.getTemplateId(), tenantId,
                Map.of("name", template.getName(), "status", template.getStatus().name())));
        return template;
    }

    @Transactional
    public WhatsAppTemplate update(String tenantId, String templateId, WhatsAppTemplateRequest request) {
        validate(request);
        WhatsAppTemplate template = require(tenantId, templateId);
        template.update(request.name().trim(), normalizedLanguage(request.language()), category(request), request.headerText(),
                request.bodyText().trim(), request.footerText(), request.mediaUrl(), json(request.buttons()),
                json(request.listSections()), request.providerTemplateId());
        WhatsAppTemplate saved = templates.save(template);
        events.publish(DomainEvent.forTenant("WhatsAppTemplateUpdated", templateId, tenantId,
                Map.of("status", saved.getStatus().name())));
        return saved;
    }

    @Transactional
    public WhatsAppTemplate approve(String tenantId, String templateId, String providerTemplateId) {
        WhatsAppTemplate template = require(tenantId, templateId);
        if (providerTemplateId == null || providerTemplateId.isBlank()) {
            throw new IllegalArgumentException("providerTemplateId is required when approving a template");
        }
        template.approve(providerTemplateId);
        WhatsAppTemplate saved = templates.save(template);
        events.publish(DomainEvent.forTenant("WhatsAppTemplateApproved", templateId, tenantId,
                Map.of("providerTemplateId", providerTemplateId.trim())));
        return saved;
    }

    private WhatsAppTemplate require(String tenantId, String templateId) {
        return templates.findByTenantIdAndTemplateId(tenantId, templateId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown WhatsApp template: " + templateId));
    }

    private void validate(WhatsAppTemplateRequest request) {
        if (request == null || request.name() == null || !request.name().matches("[a-z0-9_]{1,120}")) {
            throw new IllegalArgumentException("Template name must contain 1-120 lowercase letters, numbers, or underscores");
        }
        if (request.bodyText() == null || request.bodyText().isBlank() || request.bodyText().length() > 4000) {
            throw new IllegalArgumentException("Template bodyText is required and must be at most 4000 characters");
        }
        if (request.mediaUrl() != null && !request.mediaUrl().isBlank()) {
            try {
                URI uri = URI.create(request.mediaUrl());
                if (!"https".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("Template mediaUrl must use HTTPS");
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Template mediaUrl must be a valid HTTPS URL");
            }
        }
        if (request.buttons() != null && request.buttons().size() > 3) {
            throw new IllegalArgumentException("WhatsApp templates support at most three buttons");
        }
        if (request.listSections() != null && request.listSections().size() > 10) {
            throw new IllegalArgumentException("WhatsApp templates support at most ten list sections");
        }
    }

    private WhatsAppTemplateCategory category(WhatsAppTemplateRequest request) {
        return request.category() == null ? WhatsAppTemplateCategory.UTILITY : request.category();
    }

    private String normalizedLanguage(String language) {
        return language == null || language.isBlank() ? "en" : language.trim().toLowerCase();
    }

    private String json(Object value) {
        try { return mapper.writeValueAsString(value == null ? List.of() : value); }
        catch (JsonProcessingException exception) { throw new IllegalArgumentException("Template components must be valid JSON", exception); }
    }
}
