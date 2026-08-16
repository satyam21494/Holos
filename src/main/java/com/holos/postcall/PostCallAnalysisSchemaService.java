package com.holos.postcall;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    public void disable(String tenantId, String name) {
        PostCallAnalysisSchema entity = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new IllegalArgumentException("Unknown schema: " + name));
        entity.disable();
        repository.save(entity);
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
