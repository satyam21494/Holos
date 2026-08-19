package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

public record SubmitSenderIdRequest(@NotBlank String desiredSenderId) {
}
