package com.holos.models;

/**
 * {@link #LIVE}: a tenant can actually have a call handled by this model today. As of this catalog,
 * that is exactly one entry — {@code gpt-realtime-1.5} via {@code REALTIME_PROVIDER=openai}
 * (see {@code OpenAiRealtimeSessionClient}). {@code AgentVersion.llmModel} is now wired through
 * ({@code OpenAiRealtimeSessionClient.resolveModel}, via {@code CallSession.getLlmModel()}), so an
 * agent version can select a specific model per tenant/agent — {@code agent.realtime.openai-model}
 * is only the fallback once nothing more specific is set. {@link ModelCatalogController}/
 * {@link ModelCatalogEntry#integrationStatus()} still marks {@code gpt-realtime-mini} {@link #PLANNED},
 * not {@code LIVE}: the runtime plumbing works for any string a version's {@code llmModel} names,
 * but nothing in the console UI yet lets a person pick it from this catalog rather than typing it —
 * see {@code AgentSidebar}'s Model dropdown, which still only offers the one catalog entry marked
 * {@code LIVE}.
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
