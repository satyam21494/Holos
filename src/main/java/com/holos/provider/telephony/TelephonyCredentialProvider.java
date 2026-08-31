package com.holos.provider.telephony;

/** The telephony/SMS vendors this codebase integrates against — see {@code AgentProperties.Voice}'s
 * own nested classes. {@link #TWILIO} and {@link #PLIVO} are voice providers (real-time bidirectional
 * audio streaming, confirmed for both — see {@code docs/holos-rebuild-plan.md} #13); {@link #EXOTEL},
 * {@link #KALEYRA}, and {@link #HOLOS_GATEWAY} are India SMS/DLT providers. Plivo currently supports
 * credential storage and subaccount auto-provisioning only, not live call handling — see
 * {@code PlivoSubaccountClient}'s own javadoc for why that boundary is deliberate.
 *
 * <p>{@link #HOLOS_GATEWAY} is the platform's own in-house SMS gateway, not a third-party vendor —
 * the real default for India SMS as of the decision to move off Exotel (see
 * {@code MarketRoutedSmsProviderPort}). {@link #EXOTEL} stays in this enum and its adapter
 * ({@code ExotelSmsClient}) stays in the codebase, wired but unused by default routing — the same
 * "dormant, recoverable from git history, not deleted" treatment A7 gave the old ICICI adapter —
 * rather than ripping out a working, tested integration on a routing decision alone. */
public enum TelephonyCredentialProvider {
    TWILIO,
    EXOTEL,
    PLIVO,
    KALEYRA,
    HOLOS_GATEWAY
}
