package com.holos.agent;

/**
 * Thrown when a {@link FlowGraph} would violate the phase-ordering invariant, reference an unknown
 * node, or otherwise fail to save. Deliberately unchecked and deliberately fatal to the save — see
 * {@link FlowGraphValidator}.
 */
public class FlowGraphValidationException extends RuntimeException {

    public FlowGraphValidationException(String message) {
        super(message);
    }
}
