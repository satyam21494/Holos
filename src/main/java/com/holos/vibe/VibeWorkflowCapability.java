package com.holos.vibe;

import com.holos.tools.ToolAuthLevel;
import java.util.List;

/** The deliberately small contract exposed to a generation provider. */
public record VibeWorkflowCapability(
        String workflowKey,
        List<String> requiredSlots,
        ToolAuthLevel requiredAuthLevel,
        boolean requiresConfirmation
) {
}
