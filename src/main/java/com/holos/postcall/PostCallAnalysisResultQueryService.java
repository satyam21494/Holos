package com.holos.postcall;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped reads over stored post-call analysis results and their delivery attempts — the
 * "stored for API/dashboard read" half of Stage 4's post-call analysis item, now with an actual
 * reader. {@link PostCallAnalysisRunner} is the sole writer; nothing here mutates state.
 */
@Service
public class PostCallAnalysisResultQueryService {

    private final PostCallAnalysisResultRepository resultRepository;
    private final PostCallAnalysisDeliveryRepository deliveryRepository;
    private final ObjectMapper objectMapper;

    public PostCallAnalysisResultQueryService(
            PostCallAnalysisResultRepository resultRepository,
            PostCallAnalysisDeliveryRepository deliveryRepository,
            ObjectMapper objectMapper
    ) {
        this.resultRepository = resultRepository;
        this.deliveryRepository = deliveryRepository;
        this.objectMapper = objectMapper;
    }

    /** {@code sessionId} narrows to one call's results when supplied; every one of the tenant's results otherwise. */
    public List<PostCallAnalysisResult> listForTenant(String tenantId, String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            return resultRepository.findByTenantIdAndSessionIdOrderByEvaluatedAtDesc(tenantId, sessionId);
        }
        return resultRepository.findByTenantIdOrderByEvaluatedAtDesc(tenantId);
    }

    /**
     * Filters by tenant and result id together, so a result belonging to another tenant and one
     * that never existed are indistinguishable to the caller.
     */
    public PostCallAnalysisResult requireForTenant(String tenantId, String resultId) {
        return resultRepository.findByTenantIdAndResultId(tenantId, resultId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown result: " + resultId));
    }

    /**
     * Ownership is established by {@link #requireForTenant} before the delivery lookup even runs —
     * {@code PostCallAnalysisDeliveryRepository} has no tenant column of its own to filter by, so
     * this is the only place that check happens, not something the repository query can do for us.
     */
    public List<PostCallAnalysisDelivery> deliveriesForResult(String tenantId, String resultId) {
        PostCallAnalysisResult result = requireForTenant(tenantId, resultId);
        return deliveryRepository.findByResultId(result.getResultId());
    }

    public Map<String, String> readFieldValues(PostCallAnalysisResult result) {
        try {
            return objectMapper.readValue(result.getFieldValuesJson(), new TypeReference<Map<String, String>>() { });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize post-call analysis result.", exception);
        }
    }
}
