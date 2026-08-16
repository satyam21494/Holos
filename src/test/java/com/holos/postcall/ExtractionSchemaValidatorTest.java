package com.holos.postcall;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class ExtractionSchemaValidatorTest {

    private final ExtractionSchemaValidator validator = new ExtractionSchemaValidator();

    @Test
    void aSchemaWithNoFieldsIsRejected() {
        assertThatThrownBy(() -> validator.validate(new ExtractionSchema(List.of())))
                .isInstanceOf(ExtractionSchemaValidationException.class)
                .hasMessageContaining("at least one field");
    }

    @Test
    void duplicateFieldKeysAreRejected() {
        ExtractionSchema schema = new ExtractionSchema(List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of()),
                new AnalysisField("outcome", "Outcome again", AnalysisFieldType.BOOLEAN, List.of())
        ));

        assertThatThrownBy(() -> validator.validate(schema))
                .isInstanceOf(ExtractionSchemaValidationException.class)
                .hasMessageContaining("Duplicate field key: outcome");
    }

    @Test
    void aWellFormedMultiFieldSchemaPasses() {
        ExtractionSchema schema = new ExtractionSchema(List.of(
                new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of()),
                new AnalysisField("hold_minutes", "Hold time", AnalysisFieldType.NUMBER, List.of()),
                new AnalysisField("reason", "Reason given", AnalysisFieldType.TEXT, List.of()),
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.SELECTOR,
                        List.of("resolved", "escalated", "abandoned"))
        ));

        assertThatCode(() -> validator.validate(schema)).doesNotThrowAnyException();
    }
}
