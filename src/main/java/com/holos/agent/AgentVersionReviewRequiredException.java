package com.holos.agent;

/** Production promotion was refused because the version lacks a current, valid approval. */
public class AgentVersionReviewRequiredException extends RuntimeException {

    public AgentVersionReviewRequiredException(String message) {
        super(message);
    }
}
