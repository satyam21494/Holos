package com.holos.provider.telephony;

/** {@code friendlyName} is optional -- {@code TenantTelephonyCredentialService.provisionTwilioSubaccount}
 * defaults to the tenant id itself when omitted, since Twilio requires some friendly name. */
public record ProvisionTwilioSubaccountRequest(String friendlyName) {
}
