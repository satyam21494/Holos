package com.holos.models;

/** The model's own vendor — distinct from {@code CrmProvider}/{@code VoiceProvider} etc.,
 * which name Holos's own integration adapters, not the underlying AI vendor. */
public enum ModelProviderName {
    OPENAI,
    ANTHROPIC,
    GOOGLE
}
