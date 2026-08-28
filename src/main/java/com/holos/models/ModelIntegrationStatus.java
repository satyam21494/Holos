package com.holos.models;

/**
 * {@link #LIVE}: a tenant can actually have a call handled by this model today. As of this catalog,
 * that is exactly one entry — {@code gpt-realtime-1.5} via {@code REALTIME_PROVIDER=openai}
 * (see {@code OpenAiRealtimeSessionClient}) — and even that is a single platform-wide config value
 * ({@code agent.realtime.openai-model}), not yet selectable per tenant or per agent version despite
 * {@code AgentVersion.llmModel} existing as a column; nothing in the runtime reads it yet.
 *
 * <p>{@link #PLANNED}: real pricing, not yet reachable by any call. Every {@link ModelCategory#TEXT_LLM}
 * entry is planned for the same underlying reason — Holos has no cascading STT/LLM/TTS pipeline
 * (the architecture every one of these models would need to back a voice agent); only
 * speech-to-speech models can be LIVE until that pipeline exists.
 */
public enum ModelIntegrationStatus {
    LIVE,
    PLANNED
}
