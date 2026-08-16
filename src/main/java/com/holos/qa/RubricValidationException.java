package com.holos.qa;

/**
 * Thrown when a {@link ScoringRubric} would violate a cross-criterion invariant — a duplicate
 * criterion key, or no criteria at all. Deliberately unchecked and deliberately fatal to the save;
 * see {@link RubricValidator}.
 */
public class RubricValidationException extends RuntimeException {

    public RubricValidationException(String message) {
        super(message);
    }
}
