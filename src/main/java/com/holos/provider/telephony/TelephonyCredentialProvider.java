package com.holos.provider.telephony;

/** Exotel and Twilio are the only two telephony/SMS vendors this codebase integrates against —
 * see {@code AgentProperties.Voice}'s own two nested classes. */
public enum TelephonyCredentialProvider {
    TWILIO,
    EXOTEL
}
