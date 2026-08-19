package com.holos.provider.telephony;

/** All four fields optional together -- leaving them null means "use the platform's own shared
 * Exotel account," the whole point of this flow being real-paperwork-but-zero-vendor-account-
 * burden. Supplying all four brings the tenant's own Exotel account too, on top of their own DLT
 * registration. */
public record ActivateDltRegistrationRequest(
        String exotelAccountSid, String exotelApiKey, String exotelApiToken, String exotelSubdomain
) {
}
