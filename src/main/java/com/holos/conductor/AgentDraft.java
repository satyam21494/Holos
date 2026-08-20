package com.holos.conductor;

/** A drafted agent, ready to become a real {@code SINGLE_PROMPT} {@code AgentVersion} — nothing
 * here has been validated for length or content beyond what {@link AgentDraftPort} itself checked;
 * {@code ConductorService} hands both fields to the same creation path a human author uses. */
public record AgentDraft(String name, String promptText) {
}
