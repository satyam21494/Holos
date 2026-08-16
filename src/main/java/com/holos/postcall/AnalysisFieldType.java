package com.holos.postcall;

/**
 * The closed vocabulary of extractable field types a tenant may declare in a post-call analysis
 * schema. Closed deliberately: whatever evaluates a schema against a transcript (an LLM-backed
 * extractor, not built yet) needs a small, fixed set of shapes it knows how to prompt for and parse
 * a response into — an open-ended type system would push that problem onto every future consumer.
 */
public enum AnalysisFieldType {
    /** A yes/no determination, e.g. "did the agent offer a refund?" */
    BOOLEAN,
    /** A short free-text extraction, e.g. "what reason did the customer give?" */
    TEXT,
    /** A numeric extraction, e.g. "how many minutes was the hold time?" */
    NUMBER,
    /** A single choice from a tenant-declared, closed list of options. */
    SELECTOR
}
