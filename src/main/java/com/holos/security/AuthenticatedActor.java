package com.holos.security;

import org.springframework.security.core.Authentication;

/**
 * Resolves "who did this" for an audit trail from a real, server-verified {@link Authentication}
 * rather than trusting a client-supplied request field for it — the H5/H6 findings in
 * {@code docs/post-pr60-production-readiness-review.md}: {@code operator} on live-call supervision
 * and {@code promotedBy}/{@code publishedBy}/{@code appliedBy}/{@code rejectedBy}/{@code requestedBy}
 * across the agent-promotion and Vibe Agent Studio review-gate endpoints were all plain strings a
 * caller could set to anything, corrupting the one place that's supposed to say who actually
 * approved a change.
 *
 * <p>When a real authenticated principal is present, its name always wins over whatever the client
 * supplied. The client-supplied value is used only as a fallback for security-disabled deployments
 * and tests ({@code agent.security.enabled=false}), where {@link Authentication} carries no real
 * identity to derive from — the same bypass {@code TenantAdminAuthorization}'s own
 * {@code @securityGate.disabled()} clause already grants at the authorization layer.
 */
public final class AuthenticatedActor {

    private AuthenticatedActor() {
    }

    public static String resolve(Authentication authentication, String suppliedFallback) {
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(String.valueOf(authentication.getPrincipal()))) {
            return authentication.getName();
        }
        return suppliedFallback;
    }
}
