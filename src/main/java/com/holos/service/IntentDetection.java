package com.holos.service;

import com.holos.domain.CallIntent;

public record IntentDetection(
        CallIntent intent,
        double confidence,
        String rationale
) {
}
