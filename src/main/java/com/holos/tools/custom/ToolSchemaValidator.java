package com.holos.tools.custom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;

/** Bounded, local schema subset. Unsupported keywords are rejected, never silently ignored. */
public final class ToolSchemaValidator {
    private static final Set<String> KEYWORDS = Set.of("type", "properties", "required", "additionalProperties",
            "items", "enum", "minLength", "maxLength", "minimum", "maximum", "minItems", "maxItems",
            "title", "description", "default", "examples", "$schema");
    private static final Set<String> TYPES = Set.of("object", "array", "string", "number", "integer", "boolean", "null");
    private final ObjectMapper mapper;
    public ToolSchemaValidator(ObjectMapper mapper) { this.mapper = mapper; }

    public void declaration(String json) { schema(read(json), 0); }
    public void validate(String json, Object value) {
        JsonNode schema = read(json);
        schema(schema, 0);
        validateNode(schema, mapper.valueToTree(value), "$", 0);
    }
    public void validateJson(String schema, String value) { validate(schema, read(value)); }

    private JsonNode read(String json) {
        if (json == null || json.length() > 65536) throw new IllegalArgumentException("JSON document exceeds allowed size.");
        try {
            JsonNode parsed = mapper.readTree(json);
            if (parsed == null) throw new IllegalArgumentException("JSON document is empty.");
            return parsed;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalArgumentException("Invalid JSON document."); }
    }
    private void schema(JsonNode s, int depth) {
        if (depth > 20 || !s.isObject()) throw new IllegalArgumentException("Schema must be an object with at most 20 nesting levels.");
        s.fieldNames().forEachRemaining(key -> {
            if (!KEYWORDS.contains(key)) throw new IllegalArgumentException("Unsupported schema keyword: " + key);
        });
        if (s.has("type") && (!s.get("type").isTextual() || !TYPES.contains(s.get("type").asText()))) {
            throw new IllegalArgumentException("Schema type must be one supported scalar type name.");
        }
        if (s.has("properties")) {
            if (!s.get("properties").isObject()) throw new IllegalArgumentException("Schema properties must be an object.");
            s.get("properties").elements().forEachRemaining(child -> schema(child, depth + 1));
        }
        if (s.has("items")) schema(s.get("items"), depth + 1);
        if (s.has("required")) {
            if (!s.get("required").isArray()) throw new IllegalArgumentException("Schema required must be an array.");
            for (JsonNode key : s.get("required")) if (!key.isTextual()) throw new IllegalArgumentException("Required names must be strings.");
        }
        if (s.has("additionalProperties") && !s.get("additionalProperties").isBoolean()) {
            throw new IllegalArgumentException("additionalProperties must be boolean.");
        }
        if (s.has("enum") && (!s.get("enum").isArray() || s.get("enum").isEmpty())) {
            throw new IllegalArgumentException("Schema enum must be a nonempty array.");
        }
        for (String key : Set.of("minLength", "maxLength", "minItems", "maxItems")) {
            if (s.has(key) && (!s.get(key).isIntegralNumber() || s.get(key).asLong() < 0 || s.get(key).asLong() > 65536)) {
                throw new IllegalArgumentException("Schema size constraints must be integers from 0 to 65536.");
            }
        }
        for (String key : Set.of("minimum", "maximum")) {
            if (s.has(key) && !s.get(key).isNumber()) throw new IllegalArgumentException("Schema numeric bounds must be numbers.");
        }
        for (String[] pair : new String[][]{{"minLength", "maxLength"}, {"minItems", "maxItems"}, {"minimum", "maximum"}}) {
            if (s.has(pair[0]) && s.has(pair[1]) && s.get(pair[0]).decimalValue().compareTo(s.get(pair[1]).decimalValue()) > 0) {
                throw new IllegalArgumentException("Schema minimum exceeds maximum.");
            }
        }
    }
    private void validateNode(JsonNode s, JsonNode v, String path, int depth) {
        if (depth > 20) throw new IllegalArgumentException("Input exceeds nesting limit.");
        boolean typeMatches = switch (s.path("type").asText("")) {
            case "object" -> v.isObject(); case "array" -> v.isArray(); case "string" -> v.isTextual();
            case "number" -> v.isNumber(); case "integer" -> v.isIntegralNumber(); case "boolean" -> v.isBoolean();
            case "null" -> v.isNull(); default -> true;
        };
        if (!typeMatches) fail(path, "type mismatch");
        if (s.has("enum")) {
            boolean found = false;
            for (JsonNode option : s.get("enum")) if (option.equals(v)) found = true;
            if (!found) fail(path, "value is not in allowed enum");
        }
        if (v.isObject()) {
            for (JsonNode key : s.path("required")) if (!v.has(key.asText())) fail(path, "required field missing");
            var it = v.fields();
            while (it.hasNext()) {
                var field = it.next();
                JsonNode child = s.path("properties").get(field.getKey());
                if (child != null) validateNode(child, field.getValue(), path + ".field", depth + 1);
                else if (s.has("additionalProperties") && !s.get("additionalProperties").asBoolean()) fail(path, "unexpected field");
            }
        }
        if (v.isArray()) {
            bounds(s, "minItems", "maxItems", v.size(), path);
            if (s.has("items")) for (JsonNode item : v) validateNode(s.get("items"), item, path + "[]", depth + 1);
        }
        if (v.isTextual()) bounds(s, "minLength", "maxLength", v.asText().codePointCount(0, v.asText().length()), path);
        if (v.isNumber()) {
            if (s.has("minimum") && v.decimalValue().compareTo(s.get("minimum").decimalValue()) < 0) fail(path, "below minimum");
            if (s.has("maximum") && v.decimalValue().compareTo(s.get("maximum").decimalValue()) > 0) fail(path, "above maximum");
        }
    }
    private void bounds(JsonNode s, String min, String max, int value, String path) {
        if (s.has(min) && value < s.get(min).asInt()) fail(path, "below minimum size");
        if (s.has(max) && value > s.get(max).asInt()) fail(path, "above maximum size");
    }
    private void fail(String path, String reason) { throw new IllegalArgumentException("Schema validation failed at " + path + ": " + reason); }
}
