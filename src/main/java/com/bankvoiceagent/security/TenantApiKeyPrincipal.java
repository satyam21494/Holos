package com.bankvoiceagent.security;

import java.util.Objects;

/**
 * Principal for a tenant-bound integration credential. The tenant comes from the matched
 * credential, never from the request path or body.
 */
public record TenantApiKeyPrincipal(String tenantId) {

    public TenantApiKeyPrincipal {
        Objects.requireNonNull(tenantId, "tenantId");
    }

    @Override
    public String toString() {
        return "tenant-api-key:" + tenantId;
    }
}
