package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

public record SubmitTemplateRequest(@NotBlank String templateText) {
}
