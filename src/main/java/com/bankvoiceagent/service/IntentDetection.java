package com.bankvoiceagent.service;

import com.bankvoiceagent.domain.CallIntent;

public record IntentDetection(
        CallIntent intent,
        double confidence,
        String rationale
) {
}
