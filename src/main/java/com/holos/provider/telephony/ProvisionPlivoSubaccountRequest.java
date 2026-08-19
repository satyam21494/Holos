package com.holos.provider.telephony;

/** {@code name} is optional -- {@code TenantTelephonyCredentialService.provisionPlivoSubaccount}
 * defaults to the tenant id itself when omitted, same as {@link ProvisionTwilioSubaccountRequest}. */
public record ProvisionPlivoSubaccountRequest(String name) {
}
