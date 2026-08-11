package com.bankvoiceagent.sessions;

import java.util.List;

public record PersistedCallSessionState(
        List<String> redactedTranscript,
        List<String> memoryFacts
) {

    public PersistedCallSessionState {
        redactedTranscript = redactedTranscript == null ? List.of() : List.copyOf(redactedTranscript);
        memoryFacts = memoryFacts == null ? List.of() : List.copyOf(memoryFacts);
    }
}
