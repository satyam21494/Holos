package com.holos.tenant.context;

import java.util.Objects;

public record TenantContext(String tenantId, TenantAccessSource source) {

    public TenantContext {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(source, "source");
    }
}
