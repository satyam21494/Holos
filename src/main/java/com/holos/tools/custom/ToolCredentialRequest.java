package com.holos.tools.custom;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.Set;

public record ToolCredentialRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Pattern(regexp = "BEARER|BASIC|HEADER") String authType,
        @Size(max = 100) String headerName,
        @Size(min = 1, max = 4000) String secret,
        @NotEmpty @Size(max = 50) Set<@Pattern(regexp = "[A-Za-z0-9_-]{1,100}") String> allowedToolNames,
        @NotBlank @Size(max = 1000) String allowedOrigin,
        @Future Instant expiresAt
) {
    @Override public String toString() { return "ToolCredentialRequest[redacted]"; }
}
