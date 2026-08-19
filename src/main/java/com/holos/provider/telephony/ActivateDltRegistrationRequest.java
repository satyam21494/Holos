package com.holos.provider.telephony;

/** {@code provider} chooses which India SMS/DLT vendor to activate against -- {@code EXOTEL}
 * (default when omitted, preserving the original behavior) or {@code KALEYRA}, per "Keep Kaleyra
 * for SMS/DLT with exotel." {@code exotelAccountSid}/{@code exotelApiKey}/{@code exotelApiToken}/
 * {@code exotelSubdomain} are named for their original Exotel-only purpose but apply generically to
 * whichever {@code provider} is chosen (e.g. for {@code KALEYRA}, {@code exotelAccountSid} is
 * Kaleyra's sid and {@code exotelApiKey} is Kaleyra's single api-key secret). All four null together
 * means "use the platform's own shared account for the chosen provider," the whole point of this
 * flow being real-paperwork-but-zero-vendor-account-burden. Supplying {@code exotelAccountSid}
 * brings the tenant's own account for that provider instead, on top of their own DLT registration. */
public record ActivateDltRegistrationRequest(
        TelephonyCredentialProvider provider,
        String exotelAccountSid, String exotelApiKey, String exotelApiToken, String exotelSubdomain
) {
}
