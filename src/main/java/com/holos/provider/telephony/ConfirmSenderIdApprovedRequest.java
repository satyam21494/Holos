package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

public record ConfirmSenderIdApprovedRequest(@NotBlank String approvedSenderId) {
}
