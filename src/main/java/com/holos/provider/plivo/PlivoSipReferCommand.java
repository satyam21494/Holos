package com.holos.provider.plivo;

public record PlivoSipReferCommand(
        String sessionId,
        String callId,
        String fromUri,
        String toUri,
        String contactUri,
        String referTo,
        long cseq,
        String wireMessage
) { }
