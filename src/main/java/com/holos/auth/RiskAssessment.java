package com.holos.auth;

public record RiskAssessment(
        RiskLevel level,
        String reasonCode
) {
}
