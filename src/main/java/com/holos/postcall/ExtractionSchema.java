package com.holos.postcall;

import java.util.List;

/**
 * The authored, JSON-serialized unit for a tenant's post-call extraction schema — stored as
 * {@code post_call_analysis_schema.fields_json} and run through {@link ExtractionSchemaValidator}
 * before it is ever persisted, the same "validate before a row is written" discipline
 * {@code AgentVersionService} already applies to {@code FlowGraph}.
 */
public record ExtractionSchema(List<AnalysisField> fields) {

    public ExtractionSchema {
        fields = fields == null ? List.of() : List.copyOf(fields);
    }
}
