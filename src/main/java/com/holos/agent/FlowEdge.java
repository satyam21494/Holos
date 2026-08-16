package com.holos.agent;

import java.util.Objects;

/** A directed transition between two {@link FlowNode} ids in a {@link FlowGraph}. */
public record FlowEdge(String from, String to) {

    public FlowEdge {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isBlank() || to.isBlank()) {
            throw new IllegalArgumentException("FlowEdge endpoints must not be blank.");
        }
    }
}
