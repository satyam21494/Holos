package com.holos.provider.mcp;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class McpStore {
    private final JdbcTemplate jdbc;
    public McpStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    List<Row> list(String tenant) {
        return jdbc.query("SELECT * FROM mcp_connector WHERE tenant_id=? ORDER BY name", McpStore::row, tenant);
    }
    Row find(String tenant, String id) {
        return jdbc.query("SELECT * FROM mcp_connector WHERE tenant_id=? AND id=?", McpStore::row, tenant, id)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP connector not found"));
    }

    @Transactional
    public Row create(String tenant, String name, String endpoint, String encrypted, boolean enabled, String actor) {
        String id = UUID.randomUUID().toString();
        Instant now = Instant.now();
        try {
            jdbc.update("""
                    INSERT INTO mcp_connector
                    (id,tenant_id,name,endpoint_url,encrypted_bearer,enabled,revision,tools_json,created_at,updated_at)
                    VALUES (?,?,?,?,?,?,1,'[]',?,?)
                    """, id, tenant, name, endpoint, encrypted, enabled, Timestamp.from(now), Timestamp.from(now));
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Connector name already exists");
        }
        audit(tenant, id, "CREATED", "SUCCESS", actor, null, 0);
        return find(tenant, id);
    }

    @Transactional
    public Row update(Row previous, String name, String endpoint, String encrypted, boolean enabled,
                      boolean resetDiscovery, String actor) {
        int count;
        try {
            count = jdbc.update("""
                    UPDATE mcp_connector SET name=?,endpoint_url=?,encrypted_bearer=?,enabled=?,revision=revision+1,
                    tools_json=?,protocol_version=?,last_test_status=?,last_test_at=?,updated_at=?
                    WHERE tenant_id=? AND id=? AND revision=?
                    """, name, endpoint, encrypted, enabled,
                    resetDiscovery ? "[]" : previous.toolsJson(), resetDiscovery ? null : previous.protocolVersion(),
                    resetDiscovery ? null : previous.lastTestStatus(), resetDiscovery ? null : timestamp(previous.lastTestAt()),
                    Timestamp.from(Instant.now()), previous.tenantId(), previous.id(), previous.revision());
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Connector name already exists");
        }
        changed(count);
        jdbc.update("DELETE FROM mcp_call_approval WHERE tenant_id=? AND connector_id=?", previous.tenantId(), previous.id());
        audit(previous.tenantId(), previous.id(), enabled ? "UPDATED" : "DISABLED", "SUCCESS", actor, null, 0);
        return find(previous.tenantId(), previous.id());
    }

    @Transactional
    public void delete(Row previous, String actor) {
        changed(jdbc.update("DELETE FROM mcp_connector WHERE tenant_id=? AND id=? AND revision=?",
                previous.tenantId(), previous.id(), previous.revision()));
        audit(previous.tenantId(), previous.id(), "DELETED", "SUCCESS", actor, null, 0);
    }

    @Transactional
    public Row discovery(Row previous, String status, String protocol, String toolsJson, String actor, long duration) {
        Instant now = Instant.now();
        changed(jdbc.update("""
                UPDATE mcp_connector SET tools_json=?,protocol_version=?,last_test_status=?,last_test_at=?,
                updated_at=?,revision=revision+1 WHERE tenant_id=? AND id=? AND revision=?
                """, toolsJson, protocol, status, Timestamp.from(now), Timestamp.from(now),
                previous.tenantId(), previous.id(), previous.revision()));
        jdbc.update("DELETE FROM mcp_call_approval WHERE tenant_id=? AND connector_id=?", previous.tenantId(), previous.id());
        audit(previous.tenantId(), previous.id(), "DISCOVERY", status, actor, null, duration);
        return find(previous.tenantId(), previous.id());
    }

    @Transactional
    public void approve(Row row, String tokenHash, String payloadHash, String actor, Instant expires, String toolName) {
        jdbc.update("DELETE FROM mcp_call_approval WHERE expires_at<?", Timestamp.from(Instant.now()));
        Integer pending = jdbc.queryForObject("SELECT COUNT(*) FROM mcp_call_approval WHERE tenant_id=? AND connector_id=? AND consumed=false",
                Integer.class, row.tenantId(), row.id());
        if (pending != null && pending >= 20) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many pending approvals");
        jdbc.update("""
                INSERT INTO mcp_call_approval
                (token_hash,tenant_id,connector_id,connector_revision,actor,payload_hash,expires_at,consumed)
                VALUES (?,?,?,?,?,?,?,false)
                """, tokenHash, row.tenantId(), row.id(), row.revision(), actor, payloadHash, Timestamp.from(expires));
        audit(row.tenantId(), row.id(), "APPROVAL_PREPARED", "SUCCESS", actor, toolName, 0);
    }

    // This transaction commits before any external call: even a timeout cannot permit a replay.
    @Transactional
    public void consume(Row row, String tokenHash, String payloadHash, String actor, String toolName) {
        int count = jdbc.update("""
                UPDATE mcp_call_approval SET consumed=true WHERE token_hash=? AND tenant_id=? AND connector_id=?
                AND connector_revision=? AND actor=? AND payload_hash=? AND consumed=false AND expires_at>?
                AND EXISTS (SELECT 1 FROM mcp_connector c WHERE c.id=? AND c.tenant_id=? AND c.revision=? AND c.enabled=true)
                """, tokenHash, row.tenantId(), row.id(), row.revision(), actor, payloadHash, Timestamp.from(Instant.now()),
                row.id(), row.tenantId(), row.revision());
        if (count != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Approval expired, consumed, or does not match this call");
        audit(row.tenantId(), row.id(), "CALL_STARTED", "APPROVED", actor, toolName, 0);
    }

    public void audit(String tenant, String id, String action, String status, String actor, String tool, long duration) {
        jdbc.update("""
                INSERT INTO mcp_connector_activity
                (id,tenant_id,connector_id,action,status,actor,tool_name,duration_ms,occurred_at) VALUES (?,?,?,?,?,?,?,?,?)
                """, UUID.randomUUID().toString(), tenant, id, action, status, actor, tool, duration, Timestamp.from(Instant.now()));
    }

    List<McpApi.Activity> activity(String tenant, String id) {
        return jdbc.query("SELECT * FROM mcp_connector_activity WHERE tenant_id=? AND connector_id=? ORDER BY occurred_at DESC LIMIT 100",
                (rs, number) -> new McpApi.Activity(rs.getString("id"), rs.getString("action"), rs.getString("status"),
                        rs.getString("actor"), rs.getString("tool_name"), rs.getLong("duration_ms"), instant(rs, "occurred_at")), tenant, id);
    }

    private static void changed(int count) {
        if (count != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Connector changed; reload and try again");
    }
    private static Timestamp timestamp(Instant value) { return value == null ? null : Timestamp.from(value); }
    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
    private static Row row(ResultSet rs, int number) throws SQLException {
        return new Row(rs.getString("id"), rs.getString("tenant_id"), rs.getString("name"),
                rs.getString("endpoint_url"), rs.getString("encrypted_bearer"), rs.getBoolean("enabled"),
                rs.getLong("revision"), rs.getString("tools_json"), rs.getString("protocol_version"),
                rs.getString("last_test_status"), instant(rs, "last_test_at"), instant(rs, "created_at"), instant(rs, "updated_at"));
    }
    record Row(String id, String tenantId, String name, String endpointUrl, String encryptedBearer,
               boolean enabled, long revision, String toolsJson, String protocolVersion, String lastTestStatus,
               Instant lastTestAt, Instant createdAt, Instant updatedAt) {
        @Override public String toString() { return "McpConnector[redacted]"; }
    }
}
