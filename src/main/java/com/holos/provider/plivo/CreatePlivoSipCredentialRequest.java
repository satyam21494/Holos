package com.holos.provider.plivo;

import jakarta.validation.constraints.NotBlank;

public record CreatePlivoSipCredentialRequest(@NotBlank String username, @NotBlank String password) { }
