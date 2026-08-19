package com.holos.provider.telephony;

/** The telephony/SMS vendors this codebase integrates against — see {@code AgentProperties.Voice}'s
 * own nested classes. {@link #TWILIO} and {@link #PLIVO} are voice providers (real-time bidirectional
 * audio streaming, confirmed for both — see {@code docs/holos-rebuild-plan.md} #13); {@link #EXOTEL}
 * and {@link #KALEYRA} are India SMS/DLT providers. Plivo currently supports credential storage and
 * subaccount auto-provisioning only, not live call handling — see {@code PlivoSubaccountClient}'s
 * own javadoc for why that boundary is deliberate. */
public enum TelephonyCredentialProvider {
    TWILIO,
    EXOTEL,
    PLIVO,
    KALEYRA
}
