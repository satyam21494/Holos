package com.holos.telephony;

/**
 * The two TRAI number series relevant to a voice-agent platform in India — see
 * docs/technology-stack.md's telephony section. Distinguished by the number's own prefix digits,
 * not a field any provider API exposes directly: {@link #searchPrefix} is what gets passed to
 * Exotel's available-numbers search to find a number that actually belongs to this series.
 */
public enum PhoneNumberSeries {
    /** BFSI/government transactional traffic. Cannot be spam-tagged. */
    TRANSACTIONAL_1600("1600"),
    /** Promotional traffic. DND-blockable. */
    PROMOTIONAL_140("140");

    private final String searchPrefix;

    PhoneNumberSeries(String searchPrefix) {
        this.searchPrefix = searchPrefix;
    }

    public String getSearchPrefix() {
        return searchPrefix;
    }
}
