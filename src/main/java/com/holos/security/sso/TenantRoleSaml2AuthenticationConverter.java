package com.holos.security.sso;

import com.holos.security.rbac.TenantRole;
import com.holos.security.rbac.TenantUserRoleAssignmentService;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.saml2.core.Saml2Error;
import org.springframework.security.saml2.provider.service.authentication.OpenSaml4AuthenticationProvider;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.security.saml2.provider.service.authentication.Saml2AuthenticationException;
import org.springframework.stereotype.Component;

/**
 * The SAML equivalent of {@link TenantRoleOidcUserService}: grants a SAML-authenticated user
 * whatever {@link TenantRole} it actually holds for the asserting party registration's tenant --
 * looked up (and, for a tenant's very first login, bootstrapped) via
 * {@link TenantUserRoleAssignmentService}, not blindly granted. Delegates to Spring Security's own
 * default response-to-authentication conversion (signature and assertion validation, principal
 * extraction) and only replaces the resulting authorities -- validation logic itself is untouched,
 * not reimplemented.
 *
 * <p>The subject key is the SAML NameID ({@link Saml2AuthenticationException}
 * {@code principal.getName()}) -- SAML has no standardized separate "email claim" the way OIDC
 * does; a NameID is commonly configured as an email address on the IdP side, but this class does
 * not assume that, it simply uses whatever NameID the assertion actually carries.
 */
@Component
public class TenantRoleSaml2AuthenticationConverter
        implements Converter<OpenSaml4AuthenticationProvider.ResponseToken, Saml2Authentication> {

    private final Converter<OpenSaml4AuthenticationProvider.ResponseToken, Saml2Authentication> delegate =
            OpenSaml4AuthenticationProvider.createDefaultResponseAuthenticationConverter();
    private final TenantUserRoleAssignmentService roleAssignmentService;

    public TenantRoleSaml2AuthenticationConverter(TenantUserRoleAssignmentService roleAssignmentService) {
        this.roleAssignmentService = roleAssignmentService;
    }

    @Override
    public Saml2Authentication convert(OpenSaml4AuthenticationProvider.ResponseToken responseToken) {
        Saml2Authentication authentication = delegate.convert(responseToken);
        String tenantId = responseToken.getToken().getRelyingPartyRegistration().getRegistrationId();
        String subject = authentication.getName();

        TenantRole role = roleAssignmentService.resolveOrBootstrap(tenantId, subject)
                .orElseThrow(() -> new Saml2AuthenticationException(new Saml2Error(
                        "no_role_assigned",
                        "No Holos role is assigned to " + subject + " for this tenant. Ask a tenant administrator to grant one.")));

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
        return new Saml2Authentication((AuthenticatedPrincipal) authentication.getPrincipal(), authentication.getSaml2Response(), authorities);
    }
}
