package com.holos.conductor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param websiteUrl required — the one thing Conductor actually fetches and reads
 * @param businessDescription optional free text, used to fill in what the site's own text
 *                             doesn't say (or when it says almost nothing at all) */
public record DraftAgentRequest(
        @NotBlank
        @Size(max = 2048)
        String websiteUrl,

        @Size(max = 2000)
        String businessDescription
) {
}
