package com.holos.postcall;

import java.time.Instant;
import java.util.List;

public record PostCallAnalysisSchemaResponse(
        String schemaId,
        String name,
        String description,
        boolean enabled,
        String webhookUrl,
        List<AnalysisField> fields,
        Instant createdAt
) {

    public static PostCallAnalysisSchemaResponse from(PostCallAnalysisSchema schema, List<AnalysisField> fields) {
        return new PostCallAnalysisSchemaResponse(
                schema.getSchemaId(),
                schema.getName(),
                schema.getDescription(),
                schema.isEnabled(),
                schema.getWebhookUrl(),
                fields,
                schema.getCreatedAt()
        );
    }
}
