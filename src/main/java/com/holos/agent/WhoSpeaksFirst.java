package com.holos.agent;

/** Who opens the call. Null on {@link AgentBehaviorConfig} means the platform default (the agent
 * speaks first), matching every real deployment in this codebase today. */
public enum WhoSpeaksFirst {
    AGENT,
    CALLER
}
