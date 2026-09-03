package com.holos.provider.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import java.util.Locale;
import java.util.regex.Pattern;

final class McpRedactor {
    private static final Pattern ASSIGNMENT = Pattern.compile(
            "(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+|((?:api[_-]?key|access[_-]?token|password|secret)\\s*[:=]\\s*)[^\\s,;\\\"}]+"
    );

    private McpRedactor() {}

    static JsonNode metadata(JsonNode value, String bearer) {
        if (value.isObject()) {
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            value.fields().forEachRemaining(entry -> result.set(entry.getKey(), metadata(entry.getValue(), bearer)));
            return result;
        }
        if (value.isArray()) {
            ArrayNode result = JsonNodeFactory.instance.arrayNode();
            value.forEach(child -> result.add(metadata(child, bearer)));
            return result;
        }
        return value.isTextual() ? TextNode.valueOf(text(value.textValue(), bearer)) : value.deepCopy();
    }

    static JsonNode redact(JsonNode value, String bearer) {
        if (value.isObject()) {
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            value.fields().forEachRemaining(entry -> {
                String key = entry.getKey().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
                boolean sensitive = key.contains("password") || key.contains("secret")
                        || key.contains("token") || key.contains("authorization")
                        || key.contains("apikey") || key.equals("cookie") || key.equals("setcookie");
                result.set(entry.getKey(), sensitive ? TextNode.valueOf("[REDACTED]") : redact(entry.getValue(), bearer));
            });
            return result;
        }
        if (value.isArray()) {
            ArrayNode result = JsonNodeFactory.instance.arrayNode();
            value.forEach(child -> result.add(redact(child, bearer)));
            return result;
        }
        return value.isTextual() ? TextNode.valueOf(text(value.textValue(), bearer)) : value.deepCopy();
    }

    static String text(String value, String bearer) {
        String clean = bearer == null || bearer.isEmpty() ? value : value.replace(bearer, "[REDACTED]");
        return ASSIGNMENT.matcher(clean).replaceAll("$1$2[REDACTED]");
    }
}
