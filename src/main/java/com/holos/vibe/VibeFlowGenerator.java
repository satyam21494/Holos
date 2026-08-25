package com.holos.vibe;

/** Provider boundary for no-code authoring. Implementations must not create tools or code. */
public interface VibeFlowGenerator {

    VibeFlowDecision generate(VibeFlowGenerationInput input);

    String providerName();
}
