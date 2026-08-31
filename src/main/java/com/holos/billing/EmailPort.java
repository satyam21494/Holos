package com.holos.billing;

/**
 * The one email-sending seam in this codebase — before this, no email/SMTP integration existed
 * anywhere (see {@code docs/production-launch-roadmap.md}'s Part 3), so a workflow that genuinely
 * needed real email (a tenant's invoice notification) had nothing to send through. Follows the
 * same {@code mock}-by-default, real-adapter-behind-a-property pattern every other real provider
 * in this codebase already uses ({@code agent.provider.email}), rather than inventing a different
 * on/off convention for this one integration.
 */
public interface EmailPort {

    /** {@code attachment} may be {@code null} for a plain-text email with nothing attached. */
    void send(String to, String subject, String bodyText, EmailAttachment attachment);
}
