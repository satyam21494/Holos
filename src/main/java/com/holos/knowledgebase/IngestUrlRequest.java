package com.holos.knowledgebase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IngestUrlRequest(@NotBlank @Size(max = 500) String url) {
}
