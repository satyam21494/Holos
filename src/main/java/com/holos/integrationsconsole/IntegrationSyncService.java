package com.holos.integrationsconsole;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.provider.crm.CrmInteraction;
import com.holos.provider.crm.CrmSyncPort;
import com.holos.provider.crm.TenantRoutedCrmSyncPort;
import jakarta.persistence.EntityNotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static com.holos.integrationsconsole.IntegrationDtos.*;
import static com.holos.integrationsconsole.IntegrationStore.*;

@Service
public class IntegrationSyncService {
    private static final Map<String, String> DEFAULT_FIELDS = Map.of("customerPhoneNumber", "customerPhoneNumber", "customerName", "customerName", "summary", "summary");
    private final IntegrationStore store;
    private final IntegrationConnections connections;
    private final IntegrationUrlPolicy urls;
    private final CrmSyncPort sync;
    private final ObjectMapper mapper;

    public IntegrationSyncService(IntegrationStore store, IntegrationConnections connections, IntegrationUrlPolicy urls,
                                  CrmSyncPort sync, ObjectMapper mapper) {
        this.store = store; this.connections = connections; this.urls = urls; this.sync = sync; this.mapper = mapper;
    }

    public Mapping mapping(String tenant, String key) {
        var c = requireCrm(tenant, key);
        var state = store.state(tenant, key);
        if (state.isEmpty() || ((Number) state.get("connection_id")).longValue() != c.id() || state.get("mapping_json") == null)
            return new Mapping("OUTBOUND", false, DEFAULT_FIELDS);
        try {
            return new Mapping("OUTBOUND", Boolean.TRUE.equals(state.get("mapping_enabled")),
                    mapper.readValue((String) state.get("mapping_json"), new TypeReference<Map<String, String>>() { }));
        } catch (java.io.IOException exception) { throw new IllegalStateException("Invalid stored field mapping", exception); }
    }

    public Mapping saveMapping(String tenant, String key, Mapping request, String actor) {
        var c = requireCrm(tenant, key);
        validateMapping(request);
        return store.transactions.execute(tx -> {
            connections.lock(tenant, c);
            store.jdbc.update("UPDATE integration_console_state SET mapping_json=?,mapping_enabled=? WHERE tenant_id=? AND connection_key=?",
                    json(request.fields()), request.enabled(), tenant, key);
            store.audit(tenant, key, "MAPPING_UPDATED", "SUCCEEDED", actor, "Outbound payload mapping saved; no provider records were changed.");
            return request;
        });
    }

    static void validateMapping(Mapping request) {
        if (!"OUTBOUND".equals(request.direction())) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Only explicit OUTBOUND CRM interaction mapping is supported");
        if (request.fields() == null || !request.fields().keySet().containsAll(Set.of("customerPhoneNumber", "summary"))
                || !DEFAULT_FIELDS.keySet().containsAll(request.fields().keySet()))
            throw new IllegalArgumentException("Mapping targets are customerPhoneNumber, customerName (optional), and summary; phone and summary are required");
        request.fields().values().forEach(source -> {
            if (source == null || !source.matches("[A-Za-z_][A-Za-z0-9_]{0,79}"))
                throw new IllegalArgumentException("Source fields must be top-level payload field names (1-80 characters)");
        });
    }

    public Job submit(String tenant, String key, SyncRequest request, String actor) {
        confirm(request.confirmed());
        if (request.idempotencyKey() == null || !request.idempotencyKey().matches("[A-Za-z0-9._:-]{1,120}"))
            throw new IllegalArgumentException("A 1-120 character idempotencyKey is required");
        if (request.payload() == null || request.payload().size() > 50 || json(request.payload()).length() > 16000)
            throw new IllegalArgumentException("A payload of at most 50 fields / 16000 characters is required");
        var c = requireCrm(tenant, key);
        requireLive(c);
        String hash = hash(json(new java.util.TreeMap<>(request.payload())));
        String id = store.transactions.execute(tx -> {
            connections.lock(tenant, c);
            var existing = store.jdbc.queryForList("SELECT * FROM integration_console_sync_job WHERE tenant_id=? AND connection_key=? AND idempotency_key=?",
                    tenant, key, request.idempotencyKey());
            if (!existing.isEmpty()) {
                var old = existing.getFirst();
                if (!hash.equals(old.get("request_hash"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already belongs to a different payload");
                return (String) old.get("id");
            }
            Mapping mapping = mapping(tenant, key);
            if (!mapping.enabled()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Enable an outbound mapping before submitting a job");
            Map<String, String> mapped = new LinkedHashMap<>();
            mapping.fields().forEach((target, source) -> {
                Object value = request.payload().get(source);
                if (value != null && !(value instanceof String)) throw new IllegalArgumentException("Mapped payload values must be strings");
                mapped.put(target, (String) value);
            });
            String phone = mapped.get("customerPhoneNumber");
            String summary = mapped.get("summary");
            String name = mapped.get("customerName");
            if (phone == null || !phone.matches("\\+?[0-9 ()-]{5,30}")) throw new IllegalArgumentException("A valid mapped customerPhoneNumber is required");
            if (summary == null || summary.isBlank() || summary.length() > 8000) throw new IllegalArgumentException("Mapped summary must contain 1-8000 characters");
            if (name != null && name.length() > 200) throw new IllegalArgumentException("Mapped customerName is too long");
            String jobId = UUID.randomUUID().toString();
            Instant now = Instant.now();
            CrmInteraction interaction = new CrmInteraction(tenant, phone, name, summary, now);
            store.jdbc.update("INSERT INTO integration_console_sync_job(id,tenant_id,connection_key,connection_id,provider,idempotency_key,request_hash,interaction_json,status,attempts,message,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,0,?,?,?)",
                    jobId, tenant, key, c.id(), c.provider(), request.idempotencyKey(), hash,
                    store.encryption.convertToDatabaseColumn(json(interaction)), "PENDING", "Confirmed outbound job queued.", timestamp(now), timestamp(now));
            store.audit(tenant, key, "SYNC_CONFIRMED", "PENDING", actor, "Explicit outbound interaction sync approved.");
            return jobId;
        });
        execute(tenant, key, id, false, actor);
        return job(tenant, key, id);
    }

    public Job retry(String tenant, String key, String id, Confirmation request, String actor) {
        confirm(request.confirmed());
        if (!request.acknowledgeDuplicateRisk()) throw new IllegalArgumentException("acknowledgeDuplicateRisk=true is required; a previous attempt may have written provider records");
        requireLive(requireCrm(tenant, key));
        execute(tenant, key, id, true, actor);
        return job(tenant, key, id);
    }

    private void execute(String tenant, String key, String id, boolean retry, String actor) {
        // Commit RUNNING before network I/O. A crash leaves an honest unknown outcome, never a fake success.
        Map<String, Object> claimed = store.transactions.execute(tx -> {
            var rows = store.jdbc.queryForList("SELECT * FROM integration_console_sync_job WHERE tenant_id=? AND connection_key=? AND id=? FOR UPDATE", tenant, key, id);
            if (rows.isEmpty()) throw new EntityNotFoundException("Sync job not found");
            var row = rows.getFirst();
            String status = (String) row.get("status");
            int attempts = ((Number) row.get("attempts")).intValue();
            if (!retry && !status.equals("PENDING")) return null;
            if (retry && (status.equals("SUCCEEDED") || status.equals("PENDING") || attempts >= 3))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Job is not eligible for retry (maximum three attempts)");
            if (retry && status.equals("RUNNING") && instant(row.get("updated_at")).isAfter(Instant.now().minusSeconds(600)))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Job is still running; uncertain jobs can only be retried after ten minutes");
            Instant next = instant(row.get("next_attempt_at"));
            if (retry && next != null && next.isAfter(Instant.now())) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Retry backoff has not elapsed");
            var c = requireCrm(tenant, key);
            connections.lock(tenant, c);
            requireLive(c);
            if (((Number) row.get("connection_id")).longValue() != c.id()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Job belongs to a replaced connection; it cannot be replayed to another account");
            var expiry = instant(store.state(tenant, key).get("expires_at"));
            if (expiry != null && !expiry.isAfter(Instant.now())) throw new ResponseStatusException(HttpStatus.CONFLICT, "CRM credential has expired");
            store.jdbc.update("UPDATE integration_console_sync_job SET status='RUNNING',attempts=attempts+1,updated_at=?,message=? WHERE id=? AND tenant_id=?",
                    timestamp(Instant.now()), "Provider request in progress; outcome is unknown until completion.", id, tenant);
            store.audit(tenant, key, retry ? "SYNC_RETRY_CONFIRMED" : "SYNC_STARTED", "RUNNING", actor, "Outbound provider write started.");
            return row;
        });
        if (claimed == null) return;
        String outcome = "SUCCEEDED";
        String message = "Provider adapter completed the outbound interaction sync.";
        try {
            var c = requireCrm(tenant, key);
            String domain = urls.baseUrl(c.provider(), c.domain());
            urls.validatePublic(domain);
            String stored = store.encryption.convertToEntityAttribute((String) claimed.get("interaction_json"));
            sync.syncInteraction(mapper.readValue(stored, CrmInteraction.class));
        } catch (Exception exception) {
            outcome = "FAILED";
            message = "Provider sync did not complete. Partial provider writes may exist; inspect the provider before a confirmed retry.";
        }
        String finalOutcome = outcome; String finalMessage = message;
        store.transactions.executeWithoutResult(tx -> {
            int attempts = ((Number) claimed.get("attempts")).intValue() + 1;
            store.jdbc.update("UPDATE integration_console_sync_job SET status=?,message=?,updated_at=?,next_attempt_at=? WHERE id=? AND tenant_id=?",
                    finalOutcome, finalMessage, timestamp(Instant.now()), outcomeTime(finalOutcome, attempts), id, tenant);
            store.audit(tenant, key, "SYNC_COMPLETED", finalOutcome, actor, finalMessage);
        });
    }

    private java.sql.Timestamp outcomeTime(String outcome, int attempts) {
        return outcome.equals("FAILED") && attempts < 3 ? timestamp(Instant.now().plusSeconds(30L * attempts)) : null;
    }

    public List<Job> jobs(String tenant, String key) {
        return store.jdbc.query("SELECT * FROM integration_console_sync_job WHERE tenant_id=? AND connection_key=? ORDER BY created_at DESC LIMIT 100",
                (rs, n) -> new Job(rs.getString("id"), rs.getString("status"), rs.getInt("attempts"), rs.getTimestamp("created_at").toInstant(),
                        rs.getTimestamp("updated_at").toInstant(), rs.getString("message"), rs.getTimestamp("next_attempt_at") == null ? null : rs.getTimestamp("next_attempt_at").toInstant()), tenant, key);
    }

    private Job job(String tenant, String key, String id) {
        return jobs(tenant, key).stream().filter(j -> j.id().equals(id)).findFirst().orElseThrow(() -> new EntityNotFoundException("Sync job not found"));
    }

    private IntegrationConnections.SecretConnection requireCrm(String tenant, String key) {
        if (!"crm".equals(key)) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Mapping and sync jobs are implemented for CRM connections only");
        return connections.require(tenant, key);
    }

    private void requireLive(IntegrationConnections.SecretConnection c) {
        if (!c.enabled() || !connections.mode("CRM").equals("LIVE") || !(sync instanceof TenantRoutedCrmSyncPort))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Live CRM routing is not enabled; no provider write was performed");
    }

    static void confirm(boolean confirmed) {
        if (!confirmed) throw new IllegalArgumentException("Explicit confirmed=true is required for this operation");
    }
    private String json(Object value) {
        try { return mapper.writeValueAsString(value); }
        catch (java.io.IOException exception) { throw new IllegalArgumentException("Invalid integration payload"); }
    }
    static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}
