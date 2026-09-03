package com.holos.postcall.extraction;

import com.holos.postcall.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequiredExtractionFieldsTest {
    private ExtractionResult extract(List<AnalysisField> fields, Map<String,String> values) {
        var properties = new PostCallExtractionProperties(); properties.setProvider("test");
        PostCallExtractionPort port = mock(PostCallExtractionPort.class);
        when(port.extract(any())).thenReturn(Optional.of(new ExtractionProposal(values, null)));
        return new PostCallExtractionGateway(port, properties).evaluate(fields, "transcript");
    }
    @Test void requiredAndConstraintsAreEnforcedOnProviderOutput() {
        var fields = List.of(new AnalysisField("score", "Score", AnalysisFieldType.NUMBER, List.of(), true,
                new AnalysisFieldConstraints(null, null, 0.0, 10.0)));
        for (var values : List.of(Map.<String,String>of(), Map.of("score", "NaN"), Map.of("score", "Infinity"), Map.of("score", "11"))) {
            var result = extract(fields, values);
            assertThat(result.validationPassed()).isFalse(); assertThat(result.fieldValues()).isEmpty();
        }
        var valid = extract(fields, Map.of("score", "9"));
        assertThat(valid.validationPassed()).isTrue(); assertThat(valid.fieldValues()).containsEntry("score", "9");
    }
    @Test void requiredTextBoundsRejectInsteadOfTruncatingInvalidValue() {
        var fields = List.of(new AnalysisField("code", "Code", AnalysisFieldType.TEXT, List.of(), true,
                new AnalysisFieldConstraints(2, 4, null, null)));
        assertThat(extract(fields, Map.of("code", "12345")).validationPassed()).isFalse();
        assertThat(extract(fields, Map.of("code", "1")).validationPassed()).isFalse();
        assertThat(extract(fields, Map.of("code", "123")).validationPassed()).isTrue();
    }
    @Test void legacySchemasStillDeserializeAndRemainOptional() throws Exception {
        var field = new com.fasterxml.jackson.databind.ObjectMapper().readValue(
                "{\"key\":\"result\",\"label\":\"Result\",\"type\":\"TEXT\",\"options\":[]}", AnalysisField.class);
        assertThat(field.required()).isFalse(); assertThat(field.constraints()).isNull();
        assertThat(extract(List.of(field), Map.of()).validationPassed()).isTrue();
    }
}
