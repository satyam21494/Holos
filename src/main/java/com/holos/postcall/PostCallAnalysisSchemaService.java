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

    public PostCallAnalysisSchemaService(
            PostCallAnalysisSchemaRepository repository,
            ExtractionSchemaValidator validator,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.validator = validator;
        this.objectMapper = objectMapper;
    }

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
        return repository.save(entity);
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
    }

    private void validateWebhookUrl(String webhookUrl) {
        URI uri;
        try {
            uri = new URI(webhookUrl);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Malformed webhook URL: " + webhookUrl);
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Only http/https webhook URLs are supported: " + webhookUrl);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Webhook URL has no host: " + webhookUrl);
        }
        try {
            InetAddress address = InetAddress.getByName(uri.getHost());
            if (PrivateAddressGuard.isBlocked(address)) {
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
            return objectMapper.writeValueAsString(schema);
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
