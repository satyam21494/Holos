package com.holos.security.sso;

import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

/**
 * Grants every OIDC-authenticated user {@code ROLE_TENANT_ADMIN}, scoped to whichever tenant their
 * IdP registration belongs to (the tenant id <em>is</em> the OAuth2 registration id -- see
 * {@link TenantOidcClientRegistrationRepository}). {@code SecurityConfig}'s existing
 * {@code /api/v1/tenants/**} rule already accepts {@code TENANT_ADMIN}; {@code TenantAccessResolver}
 * additionally confirms the authenticated registration id matches the tenant in the request path,
 * so this role grant alone does not let one tenant's SSO users reach another tenant's data.
 *
 * <p>A real, named simplification: every SSO login becomes {@code TENANT_ADMIN}, never the more
 * limited {@code AGENT_DESIGNER} role. Mapping an IdP's own group/role claims to Holos's
 * finer-grained roles is real, separate, deferred work -- the plan document's own Stage 9 checklist
 * already names {@code TENANT_ADMIN}/{@code AGENT_DESIGNER} RBAC enforcement as "declared, not
 * enforced"; this is the first thing that actually authenticates as one of those roles, not the
 * thing that finishes distinguishing between them.
 */
@Component
public class TenantAdminOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OidcUserService delegate = new OidcUserService();

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser user = delegate.loadUser(userRequest);
        if (user.getIdToken() == null) {
            throw new AuthenticationServiceException("OIDC login did not return an ID token");
        }
        List<GrantedAuthority> authorities = new ArrayList<>(user.getAuthorities());
        authorities.add(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"));
        return new DefaultOidcUser(authorities, user.getIdToken(), user.getUserInfo());
    }
}
