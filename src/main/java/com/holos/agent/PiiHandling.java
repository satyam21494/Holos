package com.holos.agent;

/**
 * How much of a call's content this agent's calls should store — the authored setting, not the
 * enforcement. {@code TranscriptRedactor} already runs a fixed, always-on redaction pass over
 * every transcript regardless of agent — this field is not yet wired to change that behavior (skip
 * redaction for {@link #EVERYTHING}, or strip further for {@link #BASIC_ATTRIBUTES_ONLY}); it
 * records the author's compliance choice, same "configuration now, enforcement wiring later" split
 * {@link DataRetentionPolicy} is in.
 */
public enum PiiHandling {
    EVERYTHING,
    EVERYTHING_EXCEPT_PII,
    BASIC_ATTRIBUTES_ONLY
}
