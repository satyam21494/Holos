package com.holos.integrationsconsole;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Service
public class IntegrationSafety {
    private final IntegrationStore store;
    private final IntegrationUrlPolicy urls;
    private final ObjectMapper mapper;
    public IntegrationSafety(IntegrationStore store, IntegrationUrlPolicy urls, ObjectMapper mapper) {
        this.store = store; this.urls = urls; this.mapper = mapper;
    }

    public void validateSetup(String provider, String token, String secondary, String domain) {
        if (provider == null || token == null || token.isBlank() || token.length() > 2800
                || token.contains("\r") || token.contains("\n")) throw new IllegalArgumentException("A valid provider credential (maximum 2800 characters) is required");
        urls.baseUrl(provider, domain);
        if (Set.of("LEADSQUARED", "POSTGRESQL", "BIGQUERY", "CALENDLY", "CAL_COM").contains(provider)
                && (secondary == null || secondary.isBlank())) throw new IllegalArgumentException("This provider requires secondaryCredential; see catalog configuration fields");
        if (secondary != null && secondary.length() > 300) throw new IllegalArgumentException("Secondary credential is too long");
    }

    public Dependencies dependencies(String tenant, String key) {
        List<Dependency> result = new ArrayList<>();
        Map<String, Object> state = store.state(tenant, key);
        if (Boolean.TRUE.equals(state.get("mapping_enabled"))) result.add(new Dependency("MAPPING", key, "Enabled outbound field mapping", true));
        store.jdbc.queryForList("SELECT id,status FROM integration_console_sync_job WHERE tenant_id=? AND connection_key=? AND status IN ('RUNNING','PENDING')", tenant, key)
                .forEach(row -> result.add(new Dependency("SYNC_JOB", (String) row.get("id"), "Unfinished outbound sync job", true)));
        var versions = store.jdbc.queryForList("SELECT v.version_id,v.tool_bindings_json,v.graph_json,a.name FROM agent_version v JOIN agent_definition a ON a.id=v.agent_definition_id WHERE a.tenant_id=? AND v.status<>'ARCHIVED'", tenant);
        for (var version : versions) {
            try {
                JsonNode bindings = mapper.readTree((String) version.get("tool_bindings_json"));
                JsonNode graph = version.get("graph_json") == null ? null : mapper.readTree((String) version.get("graph_json"));
                if (references(bindings, key) || references(graph, key))
                    result.add(new Dependency("AGENT_VERSION", (String) version.get("version_id"),
                            "Agent version: " + version.get("name"), true));
            } catch (java.io.IOException exception) {
                result.add(new Dependency("UNREADABLE_AGENT_VERSION", (String) version.get("version_id"), "Agent dependency data could not be parsed", true));
            }
        }
        return new Dependencies(key, result.stream().noneMatch(Dependency::blocking), result);
    }

    private boolean references(JsonNode node, String key) {
        if (node == null) return false;
        if (node.isTextual()) {
            String text = node.asText();
            if (text.equals(key)) return true;
            if (key.equals("calendar")) return Set.of("book_appointment", "schedule_appointment", "cancel_appointment", "find_available_slots", "check_availability").contains(text);
            if (key.equals("crm")) return Set.of("sync_crm", "crm_sync", "sync_interaction").contains(text);
            return key.startsWith("datasource:") && (text.equals(key.substring(11)) || text.equals("query_data_source"));
        }
        for (JsonNode child : node) if (references(child, key)) return true;
        return false;
    }

    public void assertCanChange(String tenant, String key) {
        if (!dependencies(tenant, key).canDisconnect())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Connection has active dependencies; disable mappings and remove agent bindings or resolve running jobs first");
    }

    public void beforeChange(String tenant, String key) {
        if (key.equals("crm") || key.equals("calendar")) {
            String table = key.equals("crm") ? "crm_connection" : "calendar_connection";
            store.jdbc.queryForList("SELECT id FROM " + table + " WHERE tenant_id=? FOR UPDATE", tenant);
        } else if (key.startsWith("datasource:")) {
            store.jdbc.queryForList("SELECT id FROM data_source_connection WHERE tenant_id=? AND name=? FOR UPDATE", tenant, key.substring(11));
        }
        assertCanChange(tenant, key);
    }

    public void connected(String tenant, String key, long id, String provider, String actor) {
        store.reset(tenant, key, id, provider);
        store.audit(tenant, key, "CONNECTED", "CONFIGURED", actor, "Provider credentials saved; connectivity has not been verified.");
    }

    public void disconnected(String tenant, String key, String actor) {
        store.jdbc.update("DELETE FROM integration_console_state WHERE tenant_id=? AND connection_key=?", tenant, key);
        store.audit(tenant, key, "DISCONNECTED", "SUCCEEDED", actor, "Local credentials removed. Revoke the application grant in the provider console if required.");
    }
}
