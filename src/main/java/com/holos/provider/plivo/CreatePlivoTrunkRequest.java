package com.holos.provider.plivo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreatePlivoTrunkRequest(
        @NotBlank String name,
        @NotNull PlivoTrunkDirection direction,
        String status,
        boolean secure,
        String ipAclUuid,
        String credentialUuid,
        String primaryUriUuid,
        String fallbackUriUuid
) { }
