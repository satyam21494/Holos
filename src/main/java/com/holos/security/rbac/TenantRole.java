package com.holos.security.rbac;

/**
 * The two tenant-scoped roles {@code SecurityConfig} has declared in its authorization rules since
 * before this package existed, previously grantable only via an external JWT claim with no local
 * record of who holds which — see {@link TenantUserRoleAssignment}'s javadoc.
 */
public enum TenantRole {
    /** Full tenant administration: SSO, API keys, billing, CRM/webhook connections, telephony provisioning, role assignment. */
    TENANT_ADMIN,
    /** Agent authoring: create/version agents, promote up to {@code STAGING}. Not tenant administration. */
    AGENT_DESIGNER
}
