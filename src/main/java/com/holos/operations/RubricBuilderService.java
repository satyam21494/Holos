package com.holos.operations;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.qa.*;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RubricBuilderService {
    private final QaRubricService rubrics; private final RubricVersionRepository versions; private final ReviewerQueueRepository queue; private final RubricAuditRepository audit; private final ObjectMapper mapper;
    public RubricBuilderService(QaRubricService rubrics, RubricVersionRepository versions, ReviewerQueueRepository queue, RubricAuditRepository audit, ObjectMapper mapper) { this.rubrics = rubrics; this.versions = versions; this.queue = queue; this.audit = audit; this.mapper = mapper; }
    @Transactional
    public RubricVersion create(String tenantId, String name, String description, List<RubricCriterion> criteria, String actor) {
        QaRubric rubric = rubrics.register(tenantId, name, description, criteria);
        RubricVersion version = versions.save(new RubricVersion(tenantId, rubric.getRubricId(), 1, json(criteria), "Initial rubric", actor));
        audit.save(new RubricAudit(tenantId, rubric.getRubricId(), version.getVersionId(), "CREATED", actor, "{}"));
        return version;
    }
    public List<RubricVersion> versions(String tenantId, String rubricId) { return versions.findByTenantIdAndRubricIdOrderByVersionNumberDesc(tenantId, rubricId); }
    @Transactional
    public RubricVersion autosave(String tenantId, String rubricId, List<RubricCriterion> criteria, String note, String actor) {
        List<RubricVersion> existing = versions(tenantId, rubricId);
        RubricVersion draft = existing.stream().filter(item -> item.getStatus() == RubricVersionStatus.DRAFT).findFirst().orElseGet(() -> new RubricVersion(tenantId, rubricId, existing.stream().mapToInt(RubricVersion::getVersionNumber).max().orElse(0) + 1, json(criteria), note, actor));
        if (draft.getStatus() == RubricVersionStatus.DRAFT) draft.autosave(json(criteria), note, actor);
        draft = versions.save(draft); audit.save(new RubricAudit(tenantId, rubricId, draft.getVersionId(), "AUTOSAVED", actor, note == null ? "{}" : note)); return draft;
    }
    @Transactional
    public RubricVersion publish(String tenantId, String rubricId, String versionId, String actor) {
        RubricVersion version = versions.findByTenantIdAndVersionId(tenantId, versionId).filter(item -> item.getRubricId().equals(rubricId)).orElseThrow(() -> new EntityNotFoundException("Unknown rubric version: " + versionId));
        version.publish(); versions.save(version); audit.save(new RubricAudit(tenantId, rubricId, versionId, "PUBLISHED", actor, "{}")); return version;
    }
    public List<RubricAudit> audit(String tenantId, String rubricId) { return audit.findByTenantIdAndRubricIdOrderByOccurredAtDesc(tenantId, rubricId); }
    public List<ReviewerQueueItem> reviewerQueue(String tenantId) { return queue.findByTenantIdOrderByCreatedAtDesc(tenantId); }
    public ReviewerQueueItem enqueue(String tenantId, String sessionId, String rubricId) { return queue.save(new ReviewerQueueItem(tenantId, sessionId, rubricId)); }
    public ReviewerQueueItem claim(String tenantId, String queueId, String actor) { ReviewerQueueItem item = item(tenantId, queueId); item.claim(actor); return queue.save(item); }
    public ReviewerQueueItem complete(String tenantId, String queueId, String actor, String notes) { ReviewerQueueItem item = item(tenantId, queueId); item.complete(actor, notes); return queue.save(item); }
    private ReviewerQueueItem item(String tenantId, String queueId) { return queue.findByTenantIdAndQueueId(tenantId, queueId).orElseThrow(() -> new EntityNotFoundException("Unknown reviewer queue item: " + queueId)); }
    private String json(List<RubricCriterion> criteria) { try { return mapper.writeValueAsString(new ScoringRubric(criteria)); } catch (Exception exception) { throw new IllegalArgumentException("Invalid rubric criteria", exception); } }
}
