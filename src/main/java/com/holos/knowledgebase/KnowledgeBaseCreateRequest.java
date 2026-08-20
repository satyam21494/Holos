package com.holos.knowledgebase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeBaseCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull KnowledgeBaseSourceType sourceType
) {
}
