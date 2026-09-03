package com.holos.postcall;

import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Cross-field invariants an {@link ExtractionSchema} must satisfy. Everything a single
 * {@link AnalysisField} can check about itself — blank key/label, a selector declaring at least two
 * non-blank options, a non-selector declaring none — is already enforced at construction on that
 * record; what is left here is exactly the part that needs to see the whole field list at once.
 */
@Component
public class ExtractionSchemaValidator {

    public void validate(ExtractionSchema schema) {
        if (schema.fields().size() > 50) throw new ExtractionSchemaValidationException("A schema may contain at most 50 fields.");
        if (schema.fields().isEmpty()) {
            throw new ExtractionSchemaValidationException("A schema must declare at least one field.");
        }
        Set<String> seenKeys = new HashSet<>();
        for (AnalysisField field : schema.fields()) {
            if (!seenKeys.add(field.key())) {
                throw new ExtractionSchemaValidationException("Duplicate field key: " + field.key());
            }
        }
    }
}
