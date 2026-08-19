package com.holos.provider.telephony;

/** Where a tenant's Twilio/Exotel credentials actually come from -- distinct from
 * {@link TelephonyCredentialProvider} (which vendor), this is who owns the account and who pays
 * the vendor bill for it. */
public enum TelephonyCredentialSource {
    /** The tenant typed in their own account's credentials; they pay the vendor directly, so
     * Holos records no usage against it. */
    TENANT_PROVIDED,
    /** The underlying vendor account is the platform's own, not the tenant's -- Holos is the one
     * paying the vendor bill for it, so every send against it must be metered back to the tenant
     * unconditionally. Covers two distinct real cases: (1) a real Twilio Subaccount created under
     * the platform's own master account via {@link TwilioSubaccountClient} -- the tenant did
     * nothing at all; (2) an Exotel row created via
     * {@code TenantTelephonyCredentialService#connectPlatformManagedExotel} -- the platform's
     * shared Exotel account, but with the tenant's *own* DLT-registered sender id/entity/template
     * (see {@link TenantDltRegistrationService}), since India's DLT requirement is tied to who's
     * sending, not which Exotel account technically makes the API call. Either way, the metering
     * obligation is identical: Holos pays the vendor, so usage must be billed forward. */
    PLATFORM_MANAGED_SUBACCOUNT,
    /** Resolver-only, never persisted on a {@link TenantTelephonyCredential} row: the tenant has
     * connected nothing at all, so {@link TenantTelephonyCredentialResolver} fell back to the
     * platform's own shared, non-subaccount credentials -- the same behavior this codebase had
     * before tenant-level credentials existed at all. */
    PLATFORM_SHARED_DEFAULT
}
