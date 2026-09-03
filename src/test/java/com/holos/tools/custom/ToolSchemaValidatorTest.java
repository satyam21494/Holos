package com.holos.tools.custom;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ToolSchemaValidatorTest {
    private final ToolSchemaValidator validator = new ToolSchemaValidator(new ObjectMapper());
    private static final String SCHEMA = """
            {"type":"object","required":["items"],"additionalProperties":false,
             "properties":{"items":{"type":"array","minItems":1,"items":{"type":"integer","minimum":1,"maximum":10}}}}
            """;
    @Test void validatesNestedTypesBoundsRequiredAndUnknownProperties() {
        validator.validate(SCHEMA, Map.of("items", List.of(1, 9)));
        for (Object value : List.of(Map.of(), Map.of("items", List.of()), Map.of("items", List.of(11)),
                Map.of("items", List.of("secret-value")), Map.of("items", List.of(1), "extra", true))) {
            assertThatThrownBy(() -> validator.validate(SCHEMA, value)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageNotContaining("secret-value");
        }
    }
    @Test void rejectsUnsupportedAndInvalidDeclarationsRatherThanPretendingToValidate() {
        for (String schema : List.of("{\"$ref\":\"https://attacker.example/schema\"}", "{\"type\":\"unknown\"}",
                "{\"required\":\"name\"}", "{\"minimum\":10,\"maximum\":1}", "[]", "null")) {
            assertThatThrownBy(() -> validator.declaration(schema)).isInstanceOf(IllegalArgumentException.class);
        }
    }
    @Test void supportsEmptyLegacySchemasAndResponseValidation() {
        validator.validate("{}", Map.of("any", "value"));
        validator.validateJson("{\"type\":\"object\",\"required\":[\"ok\"]}", "{\"ok\":true}");
        assertThatThrownBy(() -> validator.validateJson("{\"type\":\"object\"}", "invalid"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
