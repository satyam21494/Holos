package com.bankvoiceagent.auth;

public record RiskAssessment(
        RiskLevel level,
        String reasonCode
) {
}
