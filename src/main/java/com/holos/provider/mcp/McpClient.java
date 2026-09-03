package com.holos.provider.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class McpClient {
    static final Set<String> VERSIONS = Set.of("2025-11-25", "2025-06-18", "2025-03-26");
    private final McpTransport transport;
    private final ObjectMapper mapper;

    public McpClient(McpTransport transport, ObjectMapper mapper) {
        this.transport = transport;
        this.mapper = mapper;
    }

    public Discovery discover(String endpoint, String bearer) {
        Session session = new Session(endpoint, bearer);
        try {
            initialize(session);
            return new Discovery(session.protocol, list(session));
        } finally {
            transport.terminate(endpoint, bearer, session.id, session.protocol);
        }
    }

    public JsonNode call(String endpoint, String bearer, String toolName, JsonNode arguments, JsonNode expectedTool) {
        Session session = new Session(endpoint, bearer);
        try {
        initialize(session);
        ArrayNode tools = list(session);
        JsonNode fresh = null;
        for (JsonNode tool : tools) if (toolName.equals(tool.path("name").asText())) fresh = tool;
        if (fresh == null || !fresh.equals(expectedTool)) throw new McpFailure("TOOL_CHANGED_RETEST_REQUIRED");
        if ("required".equals(fresh.path("execution").path("taskSupport").asText())) {
            throw new McpFailure("TASK_EXECUTION_UNSUPPORTED");
        }
        ObjectNode params = mapper.createObjectNode().put("name", toolName);
        params.set("arguments", arguments);
        JsonNode result = rpc(session, "tools/call", params, true);
        if (!result.path("content").isArray()
                || result.has("isError") && !result.get("isError").isBoolean()) {
            throw new McpFailure("INVALID_TOOL_RESULT");
        }
        return result;
        } finally {
            transport.terminate(endpoint, bearer, session.id, session.protocol);
        }
    }

    private void initialize(Session session) {
        ObjectNode params = mapper.createObjectNode().put("protocolVersion", "2025-11-25");
        params.set("capabilities", mapper.createObjectNode());
        params.set("clientInfo", mapper.createObjectNode().put("name", "HolosMcp").put("version", "1.0"));
        JsonNode result = rpc(session, "initialize", params, true);
        String protocol = result.path("protocolVersion").asText();
        if (!VERSIONS.contains(protocol)) throw new McpFailure("UNSUPPORTED_PROTOCOL_VERSION");
        if (!result.path("capabilities").path("tools").isObject()) throw new McpFailure("TOOLS_NOT_SUPPORTED");
        session.protocol = protocol;
        rpc(session, "notifications/initialized", null, false);
    }

    private ArrayNode list(Session session) {
        ArrayNode tools = mapper.createArrayNode();
        Set<String> names = new HashSet<>();
        Set<String> cursors = new HashSet<>();
        String cursor = null;
        for (int page = 0; page < 10; page++) {
            ObjectNode params = mapper.createObjectNode();
            if (cursor != null) params.put("cursor", cursor);
            JsonNode result = rpc(session, "tools/list", params, true);
            if (!result.path("tools").isArray()) throw new McpFailure("INVALID_TOOL_LIST");
            for (JsonNode tool : result.get("tools")) {
                String name = tool.path("name").asText();
                if (!name.matches("[A-Za-z0-9_.-]{1,128}") || !names.add(name)
                        || !tool.path("inputSchema").isObject()
                        || !"object".equals(tool.path("inputSchema").path("type").asText())) {
                    throw new McpFailure("INVALID_TOOL_DEFINITION");
                }
                ObjectNode metadata = mapper.createObjectNode();
                for (String field : new String[]{"name", "title", "description", "inputSchema", "outputSchema", "annotations", "execution"}) {
                    if (tool.has(field)) metadata.set(field, tool.get(field));
                }
                tools.add(McpRedactor.metadata(metadata, session.bearer));
                if (tools.size() > 128 || tools.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > McpTransport.MAX_BODY) {
                    throw new McpFailure("TOOL_LIST_TOO_LARGE");
                }
            }
            if (!result.hasNonNull("nextCursor")) return tools;
            if (!result.get("nextCursor").isTextual()) throw new McpFailure("INVALID_CURSOR");
            cursor = result.get("nextCursor").textValue();
            if (cursor.isBlank() || cursor.length() > 2048 || !cursors.add(cursor)) throw new McpFailure("INVALID_CURSOR");
        }
        throw new McpFailure("TOO_MANY_TOOL_PAGES");
    }

    private JsonNode rpc(Session session, String method, ObjectNode params, boolean responseExpected) {
        long remaining = session.deadline - System.nanoTime();
        if (remaining <= 0) throw new McpFailure("TIMEOUT");
        ObjectNode message = mapper.createObjectNode().put("jsonrpc", "2.0").put("method", method);
        if (responseExpected) message.put("id", UUID.randomUUID().toString());
        if (params != null) message.set("params", params);
        McpTransport.Reply reply = transport.exchange(session.endpoint, session.bearer,
                session.id, session.protocol, message, Duration.ofNanos(remaining));
        if ("initialize".equals(method)) session.id = reply.sessionId();
        return reply.result();
    }

    public record Discovery(String protocolVersion, ArrayNode tools) {}

    // Session state is operation-local, never cached globally or accepted from the caller.
    private static final class Session {
        final String endpoint;
        final String bearer;
        final long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        String id;
        String protocol;
        Session(String endpoint, String bearer) { this.endpoint = endpoint; this.bearer = bearer; }
    }
}
