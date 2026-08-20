package com.holos.security.login;

import com.holos.apikey.ApiKeyLookup;
import com.holos.security.TenantApiKeyPrincipal;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Lets a tenant sign in to the browser console with the credential this product already issues
 * them: their workspace id and an API key.
 *
 * <p>There is deliberately no new secret here. Signup creates a tenant and shows one API key once;
 * no per-user password store exists anywhere in this codebase, and inventing one (entity, hashing,
 * reset flow, migration) is a larger change than a sign-in page should smuggle in. So this reuses
 * {@link ApiKeyLookup} — the same validated, hashed, revocation-aware path
 * {@code ServiceApiKeyAuthenticationFilter} uses for the {@code X-Service-Api-Key} header — and
 * simply presents it through a form instead of a header.
 *
 * <p>The resulting principal is a {@link TenantApiKeyPrincipal}, which
 * {@code TenantAccessResolver} already knows how to entitle. That is the whole point: a signed-in
 * tenant carries their tenant on the principal, so the console no longer has to ask which
 * workspace it is looking at.
 *
 * <p>Note the authority granted is {@code ROLE_TENANT_ADMIN}, not the
 * {@code ROLE_INTEGRATION_SERVICE}/{@code ROLE_SERVICE} pair the header filter grants. The header
 * path authenticates a machine integration; this path authenticates the person holding the key in
 * a browser, and the product pages are gated on the tenant-facing roles.
 */
@Component
public class WorkspaceApiKeyAuthenticationProvider implements AuthenticationProvider {

    private final ApiKeyLookup apiKeyLookup;

    public WorkspaceApiKeyAuthenticationProvider(ApiKeyLookup apiKeyLookup) {
        this.apiKeyLookup = apiKeyLookup;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String workspace = normalize(authentication.getName());
        String apiKey = authentication.getCredentials() == null
                ? null
                : String.valueOf(authentication.getCredentials());
        if (workspace == null || apiKey == null || apiKey.isBlank()) {
            return null;
        }

        String owningTenant = apiKeyLookup.resolveTenantId(apiKey).orElse(null);
        if (owningTenant == null) {
            // Not a key we know. Returning null rather than throwing lets the provider chain fall
            // through cleanly -- this provider simply has nothing to say about these credentials.
            return null;
        }
        if (!workspace.equals(normalize(owningTenant))) {
            // A real key, but for a different workspace than the one named. This one does throw:
            // the credential was recognised, so the mismatch is a genuine failed sign-in and should
            // not be reported as "unknown user".
            throw new BadCredentialsException("That API key does not belong to this workspace.");
        }

        return new UsernamePasswordAuthenticationToken(
                new TenantApiKeyPrincipal(owningTenant),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
