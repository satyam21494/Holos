package com.holos.tenant.market;

/**
 * Which region's default provider bindings a tenant gets — telephony, STT/TTS, payments, and
 * compliance posture all follow from this one setting.
 *
 * <p>India-first with a Global path built in: the same tenant record, same ports, same code. A
 * Global customer is a row with {@code GLOBAL} on it, not a different deployment.
 */
public enum MarketProfile {
    INDIA,
    GLOBAL
}
