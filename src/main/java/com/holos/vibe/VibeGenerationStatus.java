package com.holos.vibe;

/** Lifecycle for a no-code flow proposal. A proposal never becomes runnable by generation alone. */
public enum VibeGenerationStatus {
    VALIDATED,
    APPLIED,
    REJECTED
}
