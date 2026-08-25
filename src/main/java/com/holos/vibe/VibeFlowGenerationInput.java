package com.holos.vibe;

import com.holos.industry.IndustryType;
import java.util.List;

/** Untrusted author intent plus the server-derived allowlist that bounds generation. */
public record VibeFlowGenerationInput(
        String objective,
        String context,
        IndustryType industry,
        List<VibeWorkflowCapability> availableWorkflows,
        List<String> selectedToolBindings
) {
}
