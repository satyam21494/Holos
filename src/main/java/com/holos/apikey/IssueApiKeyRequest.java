package com.holos.apikey;

import jakarta.validation.constraints.Size;

public record IssueApiKeyRequest(@Size(max = 160) String label) {
}
