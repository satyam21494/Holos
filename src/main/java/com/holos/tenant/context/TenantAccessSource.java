package com.holos.tenant.context;

/**
 * How a tenant context was established for the current request. Recorded on audit events so a
 * reviewer can tell a claim-backed request apart from a platform-admin override or a local
 * security-disabled demo request.
 */
public enum TenantAccessSource {
    /** Tenant id matched an entitlement claim on a validated JWT. */
    JWT_CLAIM,
    /** Tenant id matched a tenant-bound API key credential. */
    TENANT_API_KEY,
    /** Tenant id matched the OIDC/SAML registration id (== tenant id) an SSO login authenticated against. */
    SSO,
    /** Caller holds the platform-admin role and may operate across tenants. */
    PLATFORM_ADMIN,
    /** Signed provider metadata or explicitly configured trusted routing (telephony webhooks). */
    TRUSTED_ROUTE,
    /** Application security is disabled (local development, demo, tests). Never valid in production. */
    SECURITY_DISABLED
}
