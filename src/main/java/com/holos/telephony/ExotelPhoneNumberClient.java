package com.holos.telephony;

import java.util.List;

/** Provider boundary for searching and purchasing an Exotel ExoPhone number. */
public interface ExotelPhoneNumberClient {

    /** Numbers whose digits contain {@code searchPrefix} — the only way this codebase has found to
     * find a number in a specific TRAI series, since Exotel's search API exposes no explicit
     * series/category filter (see {@link PhoneNumberSeries}). */
    List<ExotelAvailableNumber> searchAvailable(String searchPrefix);

    ExotelPurchasedNumber purchase(String phoneNumber, String friendlyName);
}
