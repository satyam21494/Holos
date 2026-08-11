package com.bankvoiceagent.industry;

import java.util.List;

public interface IndustryModule {

    IndustryType type();

    List<String> workflowKeys();

    default String displayName() {
        return type().displayName();
    }

    default String description() {
        return type().description();
    }
}
