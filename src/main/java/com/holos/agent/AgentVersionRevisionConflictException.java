package com.holos.agent;

/** A save was made against a version that has changed since the caller loaded it. */
public class AgentVersionRevisionConflictException extends RuntimeException {

    private final long currentRevision;

    public AgentVersionRevisionConflictException(String versionId, long expected, long currentRevision) {
        super("Version " + versionId + " changed since you loaded it (you have revision " + expected
                + ", the server has " + currentRevision + "). Reload it before saving so no one's edit is overwritten.");
        this.currentRevision = currentRevision;
    }

    public long getCurrentRevision() {
        return currentRevision;
    }
}
