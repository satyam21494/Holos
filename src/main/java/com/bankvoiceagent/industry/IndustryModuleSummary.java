package com.bankvoiceagent.industry;

import java.util.List;

public record IndustryModuleSummary(
        String slug,
        String name,
        String description,
        List<String> workflowKeys
) {

    public static IndustryModuleSummary from(IndustryModule module) {
        return new IndustryModuleSummary(
                module.type().slug(),
                module.displayName(),
                module.description(),
                List.copyOf(module.workflowKeys())
        );
    }
}
