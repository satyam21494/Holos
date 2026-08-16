package com.holos.postcall;

/**
 * Thrown when an {@link ExtractionSchema} would violate a cross-field invariant — a duplicate field
 * key, or no fields at all. Deliberately unchecked and deliberately fatal to the save; see
 * {@link ExtractionSchemaValidator}.
 */
public class ExtractionSchemaValidationException extends RuntimeException {

    public ExtractionSchemaValidationException(String message) {
        super(message);
    }
}
