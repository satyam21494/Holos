package com.bankvoiceagent.controller;

import jakarta.validation.constraints.Size;

public record AiSessionRequest(
        @Size(max = 80)
        String sessionId,

        @Size(max = 40)
        String callerPhoneNumber,

        @Size(max = 160)
        String deviceId,

        @Size(max = 80)
        String tenantId
) {
}
