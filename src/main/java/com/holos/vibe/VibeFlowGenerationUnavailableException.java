package com.holos.vibe;

/** A configured generation provider could not safely return a constrained flow decision. */
public class VibeFlowGenerationUnavailableException extends RuntimeException {

    public VibeFlowGenerationUnavailableException(String message) {
        super(message);
    }
}
