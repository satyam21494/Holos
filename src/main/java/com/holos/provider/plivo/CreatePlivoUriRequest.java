package com.holos.provider.plivo;

import jakarta.validation.constraints.NotBlank;

public record CreatePlivoUriRequest(
        @NotBlank String name,
        @NotBlank String uri,
        boolean authenticationNeeded,
        String username,
        String password
) { }
