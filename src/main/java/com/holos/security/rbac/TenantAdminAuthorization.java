package com.holos.security.rbac;

/**
 * The one authorization expression shared by every tenant-administration controller (SSO, API
 * keys, billing, CRM/webhook connections, telephony provisioning, role assignment itself) —
 * everything under {@code /api/v1/tenants/{tenantId}/**} that is <em>not</em> agent authoring.
 * Deliberately excludes {@code AGENT_DESIGNER} and {@code SUPPORT_AGENT}: those two roles reach
 * agent-building and customer-facing workflow routes respectively, not tenant configuration.
 * {@code INTEGRATION_SERVICE}/{@code SERVICE} stay included because a tenant's own self-serve API
 * key ({@code TenantApiKeyPrincipal}, see {@code com.holos.security}) is exactly how these same
 * resources are managed programmatically today (CRM connect, webhook subscriptions, billing) —
 * excluding them would break every provider-connection feature already built and tested.
 *
 * <p>{@code @securityGate.disabled()} (see {@link SecurityGate}) makes this expression a no-op when
 * {@code agent.security.enabled=false} -- the same bypass {@code TenantAccessResolver} already
 * grants at the tenant-context layer, now mirrored at the method-security layer these six
 * controllers gained.
 */
public final class TenantAdminAuthorization {

    public static final String EXPRESSION = "@securityGate.disabled() or "
            + "hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN','ADMIN','OPERATOR','SERVICE','INTEGRATION_SERVICE')";

    private TenantAdminAuthorization() {
    }
}
