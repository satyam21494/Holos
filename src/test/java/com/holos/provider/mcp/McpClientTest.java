package com.holos.provider.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class McpClientTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final McpTransport transport = mock(McpTransport.class);
    private final McpClient client = new McpClient(transport, mapper);

    @Test void initializesListsPagesAndKeepsSessionLocalToEachOperation() throws Exception {
        AtomicInteger initialized = new AtomicInteger();
        List<String> methods = new ArrayList<>();
        when(transport.exchange(anyString(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            ObjectNode request = invocation.getArgument(4);
            String method = request.path("method").asText();
            methods.add(method);
            if (method.equals("initialize")) {
                assertThat((String) invocation.getArgument(2)).isNull();
                return new McpTransport.Reply(mapper.readTree("{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{\"tools\":{}}}"), "session-" + initialized.incrementAndGet());
            }
            assertThat((String) invocation.getArgument(2)).isEqualTo("session-" + initialized.get());
            assertThat((String) invocation.getArgument(3)).isEqualTo("2025-06-18");
            if (method.equals("notifications/initialized")) return new McpTransport.Reply(null, null);
            if (request.path("params").has("cursor")) return new McpTransport.Reply(mapper.readTree("{\"tools\":[]}"), null);
            return new McpTransport.Reply(mapper.readTree("{\"tools\":[{\"name\":\"lookup\",\"inputSchema\":{\"type\":\"object\"}}],\"nextCursor\":\"page2\"}"), null);
        });
        assertThat(client.discover("https://example.com/mcp", "tenant-a-secret").tools()).hasSize(1);
        assertThat(client.discover("https://example.com/mcp", "tenant-b-secret").tools()).hasSize(1);
        assertThat(methods).containsExactly("initialize", "notifications/initialized", "tools/list", "tools/list",
                "initialize", "notifications/initialized", "tools/list", "tools/list");
        verify(transport).terminate("https://example.com/mcp", "tenant-a-secret", "session-1", "2025-06-18");
        verify(transport).terminate("https://example.com/mcp", "tenant-b-secret", "session-2", "2025-06-18");
    }

    @Test void callsOnlyAfterFreshDiscoveryAndNeverRetries() throws Exception {
        JsonNode tool = mapper.readTree("{\"name\":\"lookup\",\"inputSchema\":{\"type\":\"object\"}}");
        List<String> methods = new ArrayList<>();
        when(transport.exchange(anyString(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            ObjectNode message = invocation.getArgument(4);
            String method = message.path("method").asText();
            methods.add(method);
            return switch (method) {
                case "initialize" -> new McpTransport.Reply(mapper.readTree("{\"protocolVersion\":\"2025-11-25\",\"capabilities\":{\"tools\":{}}}"), "s");
                case "notifications/initialized" -> new McpTransport.Reply(null, null);
                case "tools/list" -> new McpTransport.Reply(mapper.createObjectNode().set("tools", mapper.createArrayNode().add(tool)), null);
                case "tools/call" -> {
                    assertThat(message.path("params").path("arguments").path("code").asText()).isEqualTo("x");
                    throw new McpFailure("TIMEOUT");
                }
                default -> throw new AssertionError(method);
            };
        });
        assertThatThrownBy(() -> client.call("https://example.com/mcp", null, "lookup", mapper.createObjectNode().put("code", "x"), tool))
                .hasMessage("TIMEOUT");
        assertThat(methods).containsExactly("initialize", "notifications/initialized", "tools/list", "tools/call");
        methods.clear();
        assertThatThrownBy(() -> client.call("https://example.com/mcp", null, "lookup", mapper.createObjectNode(), mapper.createObjectNode()))
                .hasMessage("TOOL_CHANGED_RETEST_REQUIRED");
        assertThat(methods).doesNotContain("tools/call");
    }

    @Test void unsupportedVersionFailsClosedBeforeInitializedOrDiscovery() throws Exception {
        when(transport.exchange(anyString(), any(), isNull(), isNull(), any(), any()))
                .thenReturn(new McpTransport.Reply(mapper.readTree("{\"protocolVersion\":\"2026-07-28\",\"capabilities\":{\"tools\":{}}}"), null));
        assertThatThrownBy(() -> client.discover("https://example.com/mcp", null)).hasMessage("UNSUPPORTED_PROTOCOL_VERSION");
        verify(transport).exchange(eq("https://example.com/mcp"), isNull(), isNull(), isNull(), any(), any());
    }

    @Test void redactionPreservesSchemaPropertiesButScrubsCredentialValues() throws Exception {
        JsonNode input = mapper.readTree("{\"inputSchema\":{\"properties\":{\"token\":{\"type\":\"string\"}}},\"description\":\"secret-value\"}");
        JsonNode clean = McpRedactor.metadata(input, "secret-value");
        assertThat(clean.path("inputSchema").path("properties").path("token").path("type").asText()).isEqualTo("string");
        assertThat(clean.path("description").asText()).isEqualTo("[REDACTED]");
        JsonNode output = McpRedactor.redact(mapper.readTree("{\"access_token\":\"abc\",\"text\":\"Bearer abc and secret-value\"}"), "secret-value");
        assertThat(output.toString()).doesNotContain("abc", "secret-value");
    }
}
