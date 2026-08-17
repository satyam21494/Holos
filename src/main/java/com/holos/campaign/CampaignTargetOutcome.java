package com.holos.campaign;

/**
 * What actually happened once a dialed target's call finished, derived from Twilio's own
 * {@code CallStatus} (and, for {@code completed} calls, {@code CallDuration}) on the existing
 * {@code /voice/twilio/status} webhook — see {@code CampaignConversionTracker}. "Converted" is
 * defined here, not assumed from a provider field, since no provider reports "did this call achieve
 * its purpose": a completed call above a minimum duration means the customer actually engaged in a
 * conversation rather than picking up and immediately hanging up.
 */
public enum CampaignTargetOutcome {
    ANSWERED_CONVERTED,
    ANSWERED_NOT_CONVERTED,
    NO_ANSWER,
    BUSY,
    FAILED
}
