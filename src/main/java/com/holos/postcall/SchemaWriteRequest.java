package com.holos.postcall;

import jakarta.validation.constraints.*;
import java.util.List;

public record SchemaWriteRequest(
        @Size(max = 200) String name,
        @Size(max = 500) String description,
        @NotEmpty @Size(max = 50) List<AnalysisField> fields,
        @Size(max = 1000) String webhookUrl,
        Boolean enabled
) {}
