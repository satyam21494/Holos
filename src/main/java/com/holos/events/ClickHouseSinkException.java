package com.holos.events;

/** Thrown by {@link ClickHouseSinkClient} when a batch insert fails for any reason. */
public class ClickHouseSinkException extends RuntimeException {

    public ClickHouseSinkException(String message) {
        super(message);
    }

    public ClickHouseSinkException(String message, Throwable cause) {
        super(message, cause);
    }
}
