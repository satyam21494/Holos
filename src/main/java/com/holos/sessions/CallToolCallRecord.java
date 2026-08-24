package com.holos.sessions;

import com.holos.monitoring.LiveToolCall;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "call_tool_call")
public class CallToolCallRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tool_call_id", nullable = false, unique = true, length = 80)
    private String toolCallId;

    @Column(name = "session_id", nullable = false, length = 120)
    private String sessionId;

    @Column(name = "tenant_id", nullable = false, length = 80)
    private String tenantId;

    @Column(name = "tool_name", nullable = false, length = 120)
    private String toolName;

    @Column(name = "reference_id", length = 120)
    private String referenceId;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected CallToolCallRecord() {
    }

    public CallToolCallRecord(String tenantId, String sessionId, LiveToolCall toolCall) {
        this.toolCallId = toolCall.toolCallId();
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.toolName = toolCall.toolName();
        this.referenceId = toolCall.referenceId();
        this.status = toolCall.status();
        this.startedAt = toolCall.startedAt();
        this.completedAt = toolCall.completedAt();
    }

    public LiveToolCall toLiveToolCall() {
        return new LiveToolCall(toolCallId, toolName, referenceId, status, startedAt, completedAt);
    }
}
