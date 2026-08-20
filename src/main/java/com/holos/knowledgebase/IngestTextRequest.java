package com.holos.knowledgebase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IngestTextRequest(
        @NotBlank String text,
        @Size(max = 500) String sourceRef
) {
}
