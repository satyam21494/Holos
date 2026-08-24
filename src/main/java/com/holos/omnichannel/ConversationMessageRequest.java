package com.holos.omnichannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConversationMessageRequest(
        @NotNull ConversationDirection direction,
        @NotBlank @Size(max = 4000) String content,
        @NotBlank @Size(max = 30) String senderType
) {
}
