package com.holos.tools.custom;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "custom_tool_execution")
public class CustomToolExecution {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "execution_id", nullable = false, unique = true, length = 80) private String executionId;
    @Column(name = "tenant_id", nullable = false, length = 80) private String tenantId;
    @Column(name = "tool_name", nullable = false, length = 100) private String toolName;
    @Column(name = "session_id", length = 100) private String sessionId;
    @Column(name = "agent_version_id", length = 100) private String agentVersionId;
    @Column(nullable = false, length = 20) private String source;
    @Column(nullable = false, length = 200) private String actor;
    @Column(nullable = false, length = 40) private String status;
    @Column(name = "status_code") private Integer statusCode;
    @Column(nullable = false) private int attempts;
    @Column(name = "duration_ms", nullable = false) private long durationMs;
    @Column(name = "request_summary", nullable = false, length = 500) private String requestSummary;
    @Column(name = "response_summary", nullable = false, length = 500) private String responseSummary;
    @Column(name = "started_at", nullable = false) private Instant startedAt;
    @Column(name = "completed_at") private Instant completedAt;
    protected CustomToolExecution() {}
    CustomToolExecution(String tenant, String tool, String session, String version, String source, int fields) {
        executionId = "texec_" + UUID.randomUUID(); tenantId = tenant; toolName = tool;
        sessionId = session; agentVersionId = version; this.source = source; actor = CustomToolAudit.actor();
        status = "RUNNING"; startedAt = Instant.now(); requestSummary = fields + " input fields; all values omitted";
        responseSummary = "Pending";
    }
    void finish(String status, Integer code, int attempts, String summary) {
        this.status = status; statusCode = code; this.attempts = attempts; responseSummary = summary;
        completedAt = Instant.now(); durationMs = Math.max(0, java.time.Duration.between(startedAt, completedAt).toMillis());
    }
    public String getExecutionId() { return executionId; }
    public String getTenantId() { return tenantId; }
    public String getToolName() { return toolName; }
    public String getSessionId() { return sessionId; }
    public String getAgentVersionId() { return agentVersionId; }
    public String getSource() { return source; }
    public String getActor() { return actor; }
    public String getStatus() { return status; }
    public Integer getStatusCode() { return statusCode; }
    public int getAttempts() { return attempts; }
    public long getDurationMs() { return durationMs; }
    public String getRequestSummary() { return requestSummary; }
    public String getResponseSummary() { return responseSummary; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
}
