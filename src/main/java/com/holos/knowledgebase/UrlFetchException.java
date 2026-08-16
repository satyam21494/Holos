package com.holos.knowledgebase;

/** A URL could not be fetched — malformed, blocked by {@link SafeUrlFetcher}'s guard, or a real network/HTTP failure. */
public class UrlFetchException extends RuntimeException {

    public UrlFetchException(String message) {
        super(message);
    }
}
