package com.holos.metering;

/**
 * What a unit of usage is billed against.
 *
 * <p>Matches the per-component pricing shape used across the industry (voice infrastructure,
 * telephony, STT, TTS, and LLM metered separately) rather than a single blended per-minute rate, so
 * gross margin is computable per call rather than only per month.
 */
public enum UsageComponent {
    VOICE_INFRA,
    TELEPHONY,
    STT,
    TTS,
    LLM,
    KNOWLEDGE_BASE,
    ADDON
}
