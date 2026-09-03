package com.holos.postcall;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.net.PrivateAddressGuard;
import jakarta.persistence.EntityNotFoundException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped registration and lookup for post-call extraction schemas.
 *
 * <p>{@link #register} validates before anything is written — a malformed schema (duplicate field
 * key, no fields, a selector with fewer than two options) never reaches the database, the same
 * discipline {@code AgentVersionService} already applies to a {@code FlowGraph} before saving it.
 */
@Service
public class PostCallAnalysisSchemaService {

    private final PostCallAnalysisSchemaRepository repository;
    private final ExtractionSchemaValidator validator;
    private final ObjectMapper objectMapper;
    @org.springframework.beans.factory.annotation.Autowired private com.holos.events.EventPublisher events;

    public PostCallAnalysisSchemaService(
            PostCallAnalysisSchemaRepository repository,
            ExtractionSchemaValidator validator,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.validator = validator;
        this.objectMapper = objectMapper;
    }

    @org.springframework.transaction.annotation.Transactional
    public PostCallAnalysisSchema register(
            String tenantId, String name, String description, List<AnalysisField> fields
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Schema name is required.");
        }
        if (repository.findByTenantIdAndName(tenantId, name).isPresent()) {
            throw new IllegalArgumentException("Schema " + name + " is already declared for this tenant.");
        }
        ExtractionSchema schema = new ExtractionSchema(fields);
        validator.validate(schema);

        PostCallAnalysisSchema entity =
                new PostCallAnalysisSchema(tenantId, name, description, writeJson(schema));
        var saved = repository.save(entity);
        audit(tenantId, "POSTCALL_SCHEMA_CREATED", name);
        return saved;
    }

    @org.springframework.transaction.annotation.Transactional
    public PostCallAnalysisSchema create(String tenant, SchemaWriteRequest request) {
        if (request.webhookUrl() != null && !request.webhookUrl().isBlank()) validateWebhookUrl(request.webhookUrl());
        var entity = register(tenant, request.name(), request.description(), request.fields());
        entity.configureWebhook(blank(request.webhookUrl()));
        return repository.save(entity);
    }

    @org.springframework.transaction.annotation.Transactional
    public PostCallAnalysisSchema update(String tenant, String name, SchemaWriteRequest request) {
        var entity = require(tenant, name);
        var schema = new ExtractionSchema(request.fields());
        validator.validate(schema);
        String json = writeJson(schema);
        if (request.webhookUrl() != null && !request.webhookUrl().isBlank()) validateWebhookUrl(request.webhookUrl());
        entity.update(request.description(), json, blank(request.webhookUrl()), request.enabled());
        repository.save(entity);
        audit(tenant, "POSTCALL_SCHEMA_UPDATED", name);
        return entity;
    }

    private String blank(String value) { return value == null || value.isBlank() ? null : value; }
    private void audit(String tenant, String type, String name) {
        if (events != null) events.publish(com.holos.events.DomainEvent.forTenant(type, name, tenant,
                java.util.Map.of("actor", com.holos.tools.custom.CustomToolAudit.actor())));
    }

    /**
     * Filters by tenant and name together, so a schema declared by another tenant and one that was
     * never declared at all are indistinguishable to the caller — no row satisfies either query.
     */
    public Optional<PostCallAnalysisSchema> findEnabled(String tenantId, String name) {
        return repository.findByTenantIdAndName(tenantId, name).filter(PostCallAnalysisSchema::isEnabled);
    }

    public List<PostCallAnalysisSchema> listForTenant(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    /**
     * Unfiltered by {@code enabled}, unlike {@link #findEnabled} — a dashboard read should show a
     * disabled schema too, not hide it the way live evaluation correctly does.
     */
    public PostCallAnalysisSchema require(String tenantId, String name) {
        return repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new EntityNotFoundException("Unknown schema: " + name));
    }

    public void disable(String tenantId, String name) {
        PostCallAnalysisSchema entity = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new IllegalArgumentException("Unknown schema: " + name));
        entity.disable();
        repository.save(entity);
        audit(tenantId, "POSTCALL_SCHEMA_DISABLED", name);
    }

    /**
     * Attaches (or replaces) the webhook a schema's results are delivered to — a separate step from
     * {@link #register}, since most schemas may exist purely for dashboard read. {@code null} clears
     * delivery. The same tolerant validation {@code CustomToolDefinitionService} applies to a custom
     * tool's endpoint: reject only an address that resolves right now and turns out private; an
     * unresolvable one is let through, since DNS can be provisioned later and a registration-time
     * snapshot could not defend against DNS-rebinding anyway — the real, always-current enforcement
     * point is {@code WebhookToolInvoker}, re-checked on every actual delivery attempt.
     */
    public void configureWebhookDelivery(String tenantId, String name, String webhookUrl) {
        PostCallAnalysisSchema entity = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new IllegalArgumentException("Unknown schema: " + name));
        if (webhookUrl != null) {
            validateWebhookUrl(webhookUrl);
        }
        entity.configureWebhook(webhookUrl);
        repository.save(entity);
        audit(tenantId, "POSTCALL_SCHEMA_DELIVERY_CONFIGURED", name);
    }

    private void validateWebhookUrl(String webhookUrl) {
        URI uri;
        try {
            uri = new URI(webhookUrl);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Malformed webhook URL.");
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Only http/https webhook URLs are supported.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Webhook URL has no host.");
        }
        if (uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Webhook URL must not contain credentials, query strings, or fragments.");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(uri.getHost());
            if (java.util.Arrays.stream(addresses).anyMatch(PrivateAddressGuard::isBlocked)) {
                throw new IllegalArgumentException(
                        "Refusing to configure a webhook pointed at a private, loopback, or link-local address: "
                                + uri.getHost());
            }
        } catch (UnknownHostException exception) {
            // Not resolvable right now is not evidence of anything malicious — let it through.
        }
    }

    public List<AnalysisField> readFields(PostCallAnalysisSchema entity) {
        return readJson(entity.getFieldsJson()).fields();
    }

    private String writeJson(ExtractionSchema schema) {
        try {
            String json = objectMapper.writeValueAsString(schema);
            if (json.length() > 8000) throw new IllegalArgumentException("Serialized extraction schema exceeds 8000 characters.");
            return json;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize extraction schema.", exception);
        }
    }

    private ExtractionSchema readJson(String json) {
        try {
            return objectMapper.readValue(json, ExtractionSchema.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize extraction schema.", exception);
        }
    }
}
