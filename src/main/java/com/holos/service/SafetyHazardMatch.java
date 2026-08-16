package com.holos.service;

public record SafetyHazardMatch(
        SafetyHazardCategory category,
        String scriptedGuidance
) {
}
