package com.holos.tools.custom;

import com.holos.domain.CallSession;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomToolActivityService {
    private final CustomToolExecutionRepository repository;
    private final CustomToolAudit audit;
    public CustomToolActivityService(CustomToolExecutionRepository repository, CustomToolAudit audit) {
        this.repository = repository; this.audit = audit;
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CustomToolExecution begin(CallSession session, String name, String source, int fields) {
        var result = repository.saveAndFlush(new CustomToolExecution(session.getTenantId(), name,
                session.getSessionId(), session.getAgentVersionId(), source, fields));
        audit.record(session.getTenantId(), "CUSTOM_TOOL_EXECUTION_STARTED", result.getExecutionId(), Map.of("toolName", name, "source", source));
        return result;
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CustomToolExecution finish(CustomToolExecution execution, String status, Integer code, int attempts, String summary) {
        execution.finish(status, code, attempts, summary);
        var result = repository.saveAndFlush(execution);
        audit.record(execution.getTenantId(), "CUSTOM_TOOL_EXECUTION_FINISHED", execution.getExecutionId(),
                Map.of("toolName", execution.getToolName(), "status", status, "attempts", Integer.toString(attempts)));
        return result;
    }
    public record Page(List<CustomToolExecution> content, long totalElements, int totalPages, int number, int size) {}
    public Page search(String tenant, String tool, String status, String query, int page, int size) {
        if (page < 0 || size < 1 || size > 200) throw new IllegalArgumentException("Page must be nonnegative and size 1..200.");
        if (query != null && query.length() > 200) throw new IllegalArgumentException("Search is limited to 200 characters.");
        var result = repository.search(tenant, blank(tool), blank(status), blank(query), PageRequest.of(page, size));
        return new Page(result.getContent(), result.getTotalElements(), result.getTotalPages(), result.getNumber(), result.getSize());
    }
    public CustomToolExecution require(String tenant, String id) {
        return repository.findByTenantIdAndExecutionId(tenant, id).orElseThrow(() -> new EntityNotFoundException("Unknown tool execution."));
    }
    private String blank(String value) { return value == null || value.isBlank() ? null : value.strip(); }
}
