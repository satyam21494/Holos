package com.holos.models;

/**
 * {@link #SPEECH_TO_SPEECH} models take audio in and produce audio out in one round trip (OpenAI's
 * Realtime API family) — this is the only architecture Holos actually runs calls on today.
 * {@link #TEXT_LLM} models are text-only "brains" that would sit behind a separate STT/TTS pair in
 * a cascading pipeline — the shape every other voice-AI platform (Retell, Vapi, Bland) offers
 * alongside speech-to-speech, but one Holos has not built yet. See {@link ModelIntegrationStatus}.
 */
public enum ModelCategory {
    SPEECH_TO_SPEECH,
    TEXT_LLM
}
