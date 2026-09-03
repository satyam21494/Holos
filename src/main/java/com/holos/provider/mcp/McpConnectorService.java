package com.holos.provider.mcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class McpConnectorService {
    private static final List<String> LIMITATIONS = List.of(
            "Discovery and explicitly approved playground calls only; no graph import or runtime binding.",
            "Public HTTPS Streamable HTTP only; supported MCP versions: 2025-11-25, 2025-06-18, 2025-03-26.",
            "No OAuth, stdio, legacy SSE, stream resumption, server requests, or task execution.",
            "Remote schemas and annotations are untrusted; full JSON Schema validation is delegated to the server.",
            "Output redaction is best-effort, not comprehensive PII protection. Do not send sensitive test data.",
            "Calls are never retried automatically; a timeout or failure may occur after remote execution.");
    private final McpStore store;
    private final McpEndpointPolicy policy;
    private final McpClient client;
    private final ObjectMapper mapper;
    private final EncryptedCredentialConverter encryption = new EncryptedCredentialConverter();

    public McpConnectorService(McpStore store, McpEndpointPolicy policy, McpClient client, ObjectMapper mapper) {
        this.store = store; this.policy = policy; this.client = client; this.mapper = mapper;
    }

    public List<McpApi.Connector> list(String tenant) { return store.list(tenant).stream().map(this::response).toList(); }
    public McpApi.Connector get(String tenant, String id) { return response(store.find(tenant, id)); }
    public JsonNode tools(String tenant, String id) { return parse(store.find(tenant, id).toolsJson()); }
    public List<McpApi.Activity> activity(String tenant, String id) { return store.activity(tenant, id); }
    public McpApi.Dependencies dependencies(String tenant, String id) {
        store.find(tenant, id);
        return new McpApi.Dependencies(false, 0, List.of());
    }

    public McpApi.Connector create(String tenant, McpApi.SaveConnector request, String actor) {
        validate(request);
        String encrypted = request.bearerToken() == null ? null : encryption.convertToDatabaseColumn(request.bearerToken());
        return response(store.create(tenant, request.name().trim(), request.endpointUrl(), encrypted, request.enabled(), actor));
    }

    public McpApi.Connector update(String tenant, String id, McpApi.SaveConnector request, String actor) {
        McpStore.Row previous = store.find(tenant, id);
        validate(request);
        boolean endpointChanged = !previous.endpointUrl().equals(request.endpointUrl());
        if (endpointChanged && previous.encryptedBearer() != null && request.bearerToken() == null && !request.clearBearerToken()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Changing endpoint requires replacing or explicitly clearing the bearer credential");
        }
        String encrypted = request.clearBearerToken() ? null : request.bearerToken() == null
                ? previous.encryptedBearer() : encryption.convertToDatabaseColumn(request.bearerToken());
        boolean reset = endpointChanged || request.clearBearerToken() || request.bearerToken() != null;
        return response(store.update(previous, request.name().trim(), request.endpointUrl(), encrypted, request.enabled(), reset, actor));
    }

    public void delete(String tenant, String id, String actor) { store.delete(store.find(tenant, id), actor); }

    public McpApi.Discovery test(String tenant, String id, String actor) {
        McpStore.Row row = enabled(tenant, id);
        long start = System.nanoTime();
        McpClient.Discovery discovered;
        try {
            discovered = client.discover(row.endpointUrl(), secret(row));
        } catch (McpFailure failure) {
            McpStore.Row saved = store.discovery(row, failure.getMessage(), row.protocolVersion(), row.toolsJson(), actor, elapsed(start));
            return new McpApi.Discovery(false, failure.getMessage(), response(saved), parse(saved.toolsJson()));
        }
        McpStore.Row saved = store.discovery(row, "SUCCESS", discovered.protocolVersion(), discovered.tools().toString(), actor, elapsed(start));
        return new McpApi.Discovery(true, "SUCCESS", response(saved), discovered.tools());
    }

    public McpApi.Approval approve(String tenant, String id, McpApi.ApprovalRequest request, String actor) {
        McpStore.Row row = ready(tenant, id);
        tool(row, request.toolName());
        String payload = payloadHash(request.toolName(), request.arguments());
        String token = UUID.randomUUID() + "-" + UUID.randomUUID();
        Instant expires = Instant.now().plusSeconds(120);
        store.approve(row, hash(token), payload, actor, expires, request.toolName());
        return new McpApi.Approval(token, expires, request.toolName(),
                "This calls a real external MCP tool and may change remote data. Review the exact arguments and confirm. A timeout does not mean the action was cancelled.");
    }

    public McpApi.CallResult call(String tenant, String id, McpApi.CallRequest request, String actor) {
        McpStore.Row row = ready(tenant, id);
        if (!request.confirmed()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Explicit confirmation is required");
        JsonNode expected = tool(row, request.toolName());
        store.consume(row, hash(request.approvalToken()), payloadHash(request.toolName(), request.arguments()), actor, request.toolName());
        long start = System.nanoTime();
        try {
            String bearer = secret(row);
            JsonNode result = client.call(row.endpointUrl(), bearer, request.toolName(), request.arguments(), expected);
            boolean success = !result.path("isError").asBoolean(false);
            String status = success ? "SUCCESS" : "TOOL_ERROR";
            JsonNode redacted = McpRedactor.redact(result, bearer);
            store.audit(tenant, id, "CALL_COMPLETED", status, actor, request.toolName(), elapsed(start));
            return new McpApi.CallResult(success, status, redacted, true, elapsed(start));
        } catch (McpFailure failure) {
            store.audit(tenant, id, "CALL_COMPLETED", failure.getMessage(), actor, request.toolName(), elapsed(start));
            return new McpApi.CallResult(false, failure.getMessage(), null, true, elapsed(start));
        }
    }

    private McpStore.Row enabled(String tenant, String id) {
        McpStore.Row row = store.find(tenant, id);
        if (!row.enabled()) throw new ResponseStatusException(HttpStatus.CONFLICT, "MCP connector is disabled");
        return row;
    }
    private McpStore.Row ready(String tenant, String id) {
        McpStore.Row row = enabled(tenant, id);
        if (!"SUCCESS".equals(row.lastTestStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Successful discovery is required first");
        return row;
    }
    private JsonNode tool(McpStore.Row row, String name) {
        for (JsonNode tool : parse(row.toolsJson())) if (name.equals(tool.path("name").asText())) return tool;
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Discovered MCP tool not found");
    }
    private String secret(McpStore.Row row) { return encryption.convertToEntityAttribute(row.encryptedBearer()); }

    private void validate(McpApi.SaveConnector request) {
        if (request.name() == null || request.name().isBlank() || request.name().length() > 120
                || request.enabled() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name and enabled are required");
        policy.validate(request.endpointUrl());
        if (request.clearBearerToken() && request.bearerToken() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot set and clear bearer together");
        if (request.bearerToken() != null && (!request.bearerToken().matches("[A-Za-z0-9._~+/-]+=*")
                || request.bearerToken().length() > 4000)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid bearer credential");
        }
    }

    private McpApi.Connector response(McpStore.Row row) {
        return new McpApi.Connector(row.id(), row.name(), row.endpointUrl(), row.enabled(), row.encryptedBearer() != null,
                row.revision(), parse(row.toolsJson()).size(), row.protocolVersion(), row.lastTestStatus(), row.lastTestAt(),
                row.createdAt(), row.updatedAt(), false, LIMITATIONS);
    }
    private JsonNode parse(String value) {
        try { return mapper.readTree(value); }
        catch (JsonProcessingException exception) { throw new IllegalStateException("Invalid stored MCP metadata"); }
    }
    private String payloadHash(String name, JsonNode arguments) {
        if (arguments == null || !arguments.isObject() || arguments.toString().getBytes(StandardCharsets.UTF_8).length > 32 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arguments must be an object of at most 32 KiB");
        }
        requireDepth(arguments, 0);
        return hash(name + "\n" + canonical(arguments));
    }
    private void requireDepth(JsonNode value, int depth) {
        if (depth > 32) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arguments exceed maximum nesting depth");
        if (value.isContainerNode()) value.forEach(child -> requireDepth(child, depth + 1));
    }
    private JsonNode canonical(JsonNode value) {
        if (value.isObject()) {
            TreeMap<String, JsonNode> sorted = new TreeMap<>();
            value.fields().forEachRemaining(entry -> sorted.put(entry.getKey(), canonical(entry.getValue())));
            ObjectNode result = mapper.createObjectNode();
            sorted.forEach(result::set);
            return result;
        }
        if (value.isArray()) {
            var result = mapper.createArrayNode();
            value.forEach(child -> result.add(canonical(child)));
            return result;
        }
        return value;
    }
    private static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    private static long elapsed(long start) { return (System.nanoTime() - start) / 1_000_000; }
}
