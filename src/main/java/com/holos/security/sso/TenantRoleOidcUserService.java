package com.holos.security.sso;

import com.holos.security.rbac.TenantRole;
import com.holos.security.rbac.TenantUserRoleAssignmentService;
import java.util.List;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Grants an OIDC-authenticated user whatever {@link TenantRole} it actually holds for the tenant
 * its IdP registration belongs to (the tenant id <em>is</em> the OAuth2 registration id -- see
 * {@link TenantOidcClientRegistrationRepository}) -- looked up (and, for a tenant's very first
 * login, bootstrapped) via {@link TenantUserRoleAssignmentService}, not blindly granted. A subject
 * with no assignment and no bootstrap to claim is denied: login succeeding proves identity, not
 * entitlement. {@code SecurityConfig}'s existing {@code /api/v1/tenants/**} rule already accepts
 * both {@code TenantRole} values; {@code TenantAccessResolver} additionally confirms the
 * authenticated registration id matches the tenant in the request path, so this role grant alone
 * does not let one tenant's SSO users reach another tenant's data.
 *
 * <p>The subject key is the OIDC {@code email} claim when present (matching how
 * {@code TenantOnboardingRequest.ownerEmail} already identifies humans elsewhere in this codebase),
 * falling back to the {@code sub} claim otherwise -- some IdPs do not release email without an
 * explicit {@code email} scope grant this codebase does not currently request.
 */
@Component
public class TenantRoleOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OAuth2UserService<OidcUserRequest, OidcUser> delegate;
    private final TenantUserRoleAssignmentService roleAssignmentService;

    @Autowired
    public TenantRoleOidcUserService(TenantUserRoleAssignmentService roleAssignmentService) {
        this(roleAssignmentService, new OidcUserService());
    }

    /** Package-private: lets tests substitute a delegate that never makes a real userinfo HTTP
     * call, the same discipline every other HTTP-client-backed class in this codebase follows. */
    TenantRoleOidcUserService(TenantUserRoleAssignmentService roleAssignmentService, OAuth2UserService<OidcUserRequest, OidcUser> delegate) {
        this.roleAssignmentService = roleAssignmentService;
        this.delegate = delegate;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser user = delegate.loadUser(userRequest);
        if (user.getIdToken() == null) {
            throw new AuthenticationServiceException("OIDC login did not return an ID token");
        }

        String tenantId = userRequest.getClientRegistration().getRegistrationId();
        String subject = user.getEmail() != null ? user.getEmail() : user.getSubject();
        TenantRole role = roleAssignmentService.resolveOrBootstrap(tenantId, subject)
                .orElseThrow(() -> new OAuth2AuthenticationException(new OAuth2Error(
                        "no_role_assigned",
                        "No Holos role is assigned to " + subject + " for this tenant. Ask a tenant administrator to grant one.",
                        null
                )));

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
        return new DefaultOidcUser(authorities, user.getIdToken(), user.getUserInfo());
    }
}
