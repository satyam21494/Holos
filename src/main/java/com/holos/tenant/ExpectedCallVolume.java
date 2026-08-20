package com.holos.tenant;

/**
 * Banded expected monthly call-minute volume, captured at signup for plan/sales-routing purposes
 * only — it does not itself change what the account can do. Bands mirror the ranges a real
 * telephony-capacity conversation is had in, not an arbitrary scale.
 */
public enum ExpectedCallVolume {
    UNDER_1000,
    FROM_1000_TO_5000,
    FROM_5000_TO_20000,
    FROM_20000_TO_100000,
    FROM_100000_TO_1000000,
    OVER_1000000
}
