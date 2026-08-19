package com.holos.provider.telephony;

/** Where a tenant's Twilio/Exotel credentials actually come from -- distinct from
 * {@link TelephonyCredentialProvider} (which vendor), this is who owns the account and who pays
 * the vendor bill for it. */
public enum TelephonyCredentialSource {
    /** The tenant typed in their own account's credentials; they pay the vendor directly, so
     * Holos records no usage against it. */
    TENANT_PROVIDED,
    /** A real Twilio Subaccount, created under the platform's own master account via
     * {@link TwilioSubaccountClient} -- the tenant did nothing, but Holos is the one paying
     * Twilio for it, so every send against it must be metered back to the tenant. Persisted only
     * on rows created this way. */
    PLATFORM_MANAGED_SUBACCOUNT,
    /** Resolver-only, never persisted on a {@link TenantTelephonyCredential} row: the tenant has
     * connected nothing at all, so {@link TenantTelephonyCredentialResolver} fell back to the
     * platform's own shared, non-subaccount credentials -- the same behavior this codebase had
     * before tenant-level credentials existed at all. */
    PLATFORM_SHARED_DEFAULT
}
