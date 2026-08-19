package com.holos.provider.telephony;

/** Creates real Twilio Subaccounts under the platform's own master account -- the "zero setup
 * burden" alternative to {@code TenantTelephonyCredentialService.connect}: the tenant does
 * nothing, Twilio bills the platform, and the platform meters usage back to the tenant. */
public interface TwilioSubaccountClient {

    TwilioSubaccount createSubaccount(String friendlyName);
}
