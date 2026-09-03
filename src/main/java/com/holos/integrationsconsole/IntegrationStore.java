package com.holos.integrationsconsole;

import com.holos.provider.telephony.EncryptedCredentialConverter;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Component
public class IntegrationStore {
    final JdbcTemplate jdbc;
    final TransactionTemplate transactions;
    final EncryptedCredentialConverter encryption = new EncryptedCredentialConverter();

    public IntegrationStore(JdbcTemplate jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    Map<String, Object> state(String tenant, String key) {
        var rows = jdbc.queryForList("SELECT * FROM integration_console_state WHERE tenant_id=? AND connection_key=?", tenant, key);
        return rows.isEmpty() ? Map.of() : rows.getFirst();
    }

    // Called while the real connection row is locked; replacing credentials invalidates stale metadata.
    void reset(String tenant, String key, long id, String provider) {
        jdbc.update("DELETE FROM integration_console_state WHERE tenant_id=? AND connection_key=?", tenant, key);
        jdbc.update("INSERT INTO integration_console_state(tenant_id,connection_key,connection_id,provider,mapping_enabled) VALUES(?,?,?,?,false)",
                tenant, key, id, provider);
    }

    void ensure(String tenant, String key, long id, String provider) {
        Map<String, Object> state = state(tenant, key);
        if (state.isEmpty() || ((Number) state.get("connection_id")).longValue() != id) reset(tenant, key, id, provider);
    }

    void oauth(String tenant, String key, String refreshToken, Instant expiresAt) {
        jdbc.update("UPDATE integration_console_state SET refresh_token=?, expires_at=? WHERE tenant_id=? AND connection_key=?",
                encryption.convertToDatabaseColumn(refreshToken), timestamp(expiresAt), tenant, key);
    }

    public void audit(String tenant, String key, String action, String status, String actor, String message) {
        jdbc.update("INSERT INTO integration_console_activity(id,tenant_id,connection_key,action,status,actor,message,occurred_at) VALUES(?,?,?,?,?,?,?,?)",
                UUID.randomUUID().toString(), tenant, key, action, status,
                actor == null ? "security-disabled" : actor.substring(0, Math.min(actor.length(), 200)), message, timestamp(Instant.now()));
    }

    List<Activity> activity(String tenant, String key, int limit) {
        return jdbc.query("SELECT * FROM integration_console_activity WHERE tenant_id=? "
                        + (key == null ? "" : "AND connection_key=? ") + "ORDER BY occurred_at DESC LIMIT ?",
                (rs, n) -> new Activity(rs.getString("id"), rs.getString("connection_key"), rs.getString("action"),
                        rs.getString("status"), rs.getString("actor"), rs.getString("message"), rs.getTimestamp("occurred_at").toInstant()),
                key == null ? new Object[]{tenant, limit} : new Object[]{tenant, key, limit});
    }

    Diagnostic diagnostic(Map<String, Object> state) {
        if (state.get("checked_at") == null) return null;
        return new Diagnostic((String) state.get("diagnostic_status"), true, instant(state.get("checked_at")),
                (String) state.get("diagnostic_message"), null, ((Number) state.get("latency_ms")).longValue(),
                instant(state.get("last_successful_at")));
    }

    void diagnostic(String tenant, String key, Diagnostic result) {
        jdbc.update("UPDATE integration_console_state SET diagnostic_status=?,diagnostic_message=?,checked_at=?,latency_ms=?,last_successful_at=? WHERE tenant_id=? AND connection_key=?",
                result.status(), result.message(), timestamp(result.checkedAt()), result.latencyMs(),
                timestamp(result.lastSuccessfulAt()), tenant, key);
    }

    static Timestamp timestamp(Instant value) { return value == null ? null : Timestamp.from(value); }
    static Instant instant(Object value) {
        if (value == null) return null;
        if (value instanceof Timestamp timestamp) return timestamp.toInstant();
        if (value instanceof java.time.OffsetDateTime date) return date.toInstant();
        return (Instant) value;
    }
}
