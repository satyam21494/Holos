package com.bankvoiceagent.service;

public record SafetyHazardMatch(
        SafetyHazardCategory category,
        String scriptedGuidance
) {
}
