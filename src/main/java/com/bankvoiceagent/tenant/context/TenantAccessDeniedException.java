package com.bankvoiceagent.tenant.context;

/**
 * Raised when a request cannot establish a trustworthy tenant context. Deliberately carries no
 * detail about which tenants exist or which the caller may reach, so it cannot be used to probe
 * tenant names.
 */
public class TenantAccessDeniedException extends RuntimeException {

    public TenantAccessDeniedException(String message) {
        super(message);
    }
}
