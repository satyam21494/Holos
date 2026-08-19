package com.holos.provider.telephony;

/** Creates real Plivo Subaccounts under the platform's own master account — the same "zero setup
 * burden" role {@link TwilioSubaccountClient} plays for Twilio: the tenant does nothing, Plivo
 * bills the platform, and the platform meters usage back to the tenant. Only credential
 * provisioning, not live call handling — see {@code TelephonyCredentialProvider}'s own javadoc for
 * why that boundary is deliberate. */
public interface PlivoSubaccountClient {

    PlivoSubaccount createSubaccount(String name);
}
