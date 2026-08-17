package com.holos.qa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped registration and lookup for AI QA rubrics.
 *
 * <p>{@link #register} validates before anything is written — a malformed rubric (duplicate
 * criterion key, no criteria) never reaches the database, the same discipline
 * {@code PostCallAnalysisSchemaService} already applies to an {@code ExtractionSchema}.
 */
@Service
public class QaRubricService {

    private final QaRubricRepository repository;
    private final RubricValidator validator;
    private final ObjectMapper objectMapper;

    public QaRubricService(QaRubricRepository repository, RubricValidator validator, ObjectMapper objectMapper) {
        this.repository = repository;
        this.validator = validator;
        this.objectMapper = objectMapper;
    }

    public QaRubric register(String tenantId, String name, String description, List<RubricCriterion> criteria) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Rubric name is required.");
        }
        if (repository.findByTenantIdAndName(tenantId, name).isPresent()) {
            throw new IllegalArgumentException("Rubric " + name + " is already declared for this tenant.");
        }
        ScoringRubric rubric = new ScoringRubric(criteria);
        validator.validate(rubric);

        QaRubric entity = new QaRubric(tenantId, name, description, writeJson(rubric));
        return repository.save(entity);
    }

    /**
     * Filters by tenant and name together, so a rubric declared by another tenant and one that was
     * never declared at all are indistinguishable to the caller — no row satisfies either query.
     */
    public Optional<QaRubric> findEnabled(String tenantId, String name) {
        return repository.findByTenantIdAndName(tenantId, name).filter(QaRubric::isEnabled);
    }

    public List<QaRubric> listForTenant(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    /** Unfiltered by {@code enabled}, unlike {@link #findEnabled} — a dashboard read should show a disabled rubric too. */
    public QaRubric require(String tenantId, String name) {
        return repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new EntityNotFoundException("Unknown rubric: " + name));
    }

    public void disable(String tenantId, String name) {
        QaRubric entity = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new IllegalArgumentException("Unknown rubric: " + name));
        entity.disable();
        repository.save(entity);
    }

    /**
     * Attaches (or replaces) a rubric's sampling policy — a separate step from {@link #register},
     * the same reasoning {@code configureWebhookDelivery} already applies to a schema's webhook: a
     * rubric with no policy configured keeps evaluating every call, unchanged. Any argument left
     * {@code null} clears that dimension of sampling rather than leaving a stale value in place.
     */
    public void configureSampling(
            String tenantId,
            String name,
            Integer sampleRatePercent,
            Integer minDurationSeconds,
            Instant effectiveFrom,
            Instant effectiveUntil
    ) {
        QaRubric entity = repository.findByTenantIdAndName(tenantId, name)
                .orElseThrow(() -> new IllegalArgumentException("Unknown rubric: " + name));
        if (sampleRatePercent != null && (sampleRatePercent < 1 || sampleRatePercent > 100)) {
            throw new IllegalArgumentException("sampleRatePercent must be between 1 and 100.");
        }
        if (minDurationSeconds != null && minDurationSeconds < 0) {
            throw new IllegalArgumentException("minDurationSeconds must not be negative.");
        }
        if (effectiveFrom != null && effectiveUntil != null && !effectiveFrom.isBefore(effectiveUntil)) {
            throw new IllegalArgumentException("Sampling effectiveFrom must be before effectiveUntil.");
        }
        entity.configureSampling(sampleRatePercent, minDurationSeconds, effectiveFrom, effectiveUntil);
        repository.save(entity);
    }

    public List<RubricCriterion> readCriteria(QaRubric entity) {
        return readJson(entity.getCriteriaJson()).criteria();
    }

    private String writeJson(ScoringRubric rubric) {
        try {
            return objectMapper.writeValueAsString(rubric);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize scoring rubric.", exception);
        }
    }

    private ScoringRubric readJson(String json) {
        try {
            return objectMapper.readValue(json, ScoringRubric.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize scoring rubric.", exception);
        }
    }
}
