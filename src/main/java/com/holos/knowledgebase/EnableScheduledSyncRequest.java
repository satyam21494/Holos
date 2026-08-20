package com.holos.knowledgebase;

import jakarta.validation.constraints.NotBlank;

public record EnableScheduledSyncRequest(@NotBlank String cronSchedule) {
}
