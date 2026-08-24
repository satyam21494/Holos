package com.holos.console;

import com.holos.security.TenantApiKeyPrincipal;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.security.saml2.provider.service.authentication.Saml2AuthenticatedPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * What the browser needs to render a signed-in header: who this is, and — the part that actually
 * changes the console — which workspace they are, if any.
 *
 * <p>Before an interactive sign-in existed, no page could know its tenant, so every console page
 * asked the customer to type their workspace id into a field. A session created by
 * {@code WorkspaceApiKeyAuthenticationProvider} carries a {@link TenantApiKeyPrincipal}, so for a
 * tenant that question is now answered by the server and the field disappears.
 *
 * <p>A platform account (the built-in {@code admin}/{@code operator}/{@code auditor} logins)
 * genuinely has no single workspace — it may act across all of them — so {@code tenantId} is null
 * and the console keeps its picker. A tenant API-key session and either supported SSO session carry
 * one tenant, so all three customer login paths get the same session-derived workspace behaviour.
 *
 * <p>Deliberately unauthenticated: it is the endpoint a page calls to find out whether it is
 * signed in at all, so answering "no" has to be a 200, not a 401.
 */
@RestController
public class SessionController {

    @GetMapping("/api/session")
    public ResponseEntity<Map<String, Object>> session(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(String.valueOf(authentication.getPrincipal()))) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }

        String tenantId = tenantId(authentication);
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .sorted()
                .toList();

        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "account", tenantId != null ? tenantId : authentication.getName(),
                "kind", tenantId != null ? "workspace" : "platform",
                "tenantId", tenantId == null ? "" : tenantId,
                "roles", roles
        ));
    }

    private String tenantId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof TenantApiKeyPrincipal principal) {
            return principal.tenantId();
        }
        if (authentication instanceof OAuth2AuthenticationToken oauth2) {
            return oauth2.getAuthorizedClientRegistrationId();
        }
        if (authentication instanceof Saml2Authentication saml2
                && saml2.getPrincipal() instanceof Saml2AuthenticatedPrincipal principal) {
            return principal.getRelyingPartyRegistrationId();
        }
        return null;
    }
}
