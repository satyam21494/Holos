package com.holos.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Whether the server enforces review before a version goes live. Off by default so existing
 * tenants and API clients keep publishing exactly as before; a deployment that wants the gate sets
 * {@code agent.versioning.review.required=true}. Reviews are recorded either way.
 *
 * <ul>
 *   <li>{@code required}: PRODUCTION promotion needs the latest review of that version to be an
 *       APPROVED one written against its current content.</li>
 *   <li>{@code distinctReviewer}: the approver must not be the person promoting (four-eyes).</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "agent.versioning.review")
public class AgentVersionReviewProperties {

    private boolean required = false;
    private boolean distinctReviewer = false;

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public boolean isDistinctReviewer() { return distinctReviewer; }
    public void setDistinctReviewer(boolean distinctReviewer) { this.distinctReviewer = distinctReviewer; }
}
