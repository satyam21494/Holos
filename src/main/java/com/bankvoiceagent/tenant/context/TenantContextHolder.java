package com.bankvoiceagent.tenant.context;

import java.util.Optional;

/**
 * Per-request tenant context. Bound by {@link TenantContextInterceptor} and cleared when the
 * request completes. Never falls back to a default tenant: callers that need a tenant must use
 * {@link #require()} and fail closed.
 */
public final class TenantContextHolder {

    private static final ThreadLocal<TenantContext> CONTEXT = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    public static void set(TenantContext context) {
        CONTEXT.set(context);
    }

    public static Optional<TenantContext> current() {
        return Optional.ofNullable(CONTEXT.get());
    }

    public static TenantContext require() {
        TenantContext context = CONTEXT.get();
        if (context == null) {
            throw new TenantAccessDeniedException("Tenant context is required for this operation.");
        }
        return context;
    }

    public static String requireTenantId() {
        return require().tenantId();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
