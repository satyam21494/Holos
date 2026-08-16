package com.holos.agent;

/** Which authoring model an {@link AgentVersion} uses. */
public enum AgentType {
    /** A single system prompt, run against the LLM-fallback path. Fast to start, hard to control. */
    SINGLE_PROMPT,
    /** A phase-tagged node graph, interpreted by {@code WorkflowExecutor}. Structured, high-stakes. */
    CONVERSATION_FLOW
}
