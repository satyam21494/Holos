package com.holos.vibe;

/** A proposal may be applied once or rejected, never both. */
public class VibeFlowGenerationStateException extends RuntimeException {

    public VibeFlowGenerationStateException(String message) {
        super(message);
    }
}
