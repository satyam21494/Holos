package com.holos.provider.plivo;

import jakarta.validation.constraints.NotBlank;

public record PlivoSipReferRequest(
        @NotBlank String sessionId,
        @NotBlank String callId,
        @NotBlank String fromUri,
        @NotBlank String toUri,
        @NotBlank String contactUri,
        @NotBlank String trunkDomain,
        @NotBlank String targetE164,
        long cseq
) { }
