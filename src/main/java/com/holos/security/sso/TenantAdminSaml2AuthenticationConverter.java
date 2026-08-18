package com.holos.security.sso;

import java.util.ArrayList;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.saml2.provider.service.authentication.OpenSaml4AuthenticationProvider;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.stereotype.Component;

/**
 * The SAML equivalent of {@link TenantAdminOidcUserService}: grants every SAML-authenticated user
 * {@code ROLE_TENANT_ADMIN}, scoped to whichever tenant the asserting party registration belongs
 * to. Delegates to Spring Security's own default response-to-authentication conversion (signature
 * and assertion validation, principal extraction) and only replaces the resulting authorities --
 * validation logic itself is untouched, not reimplemented.
 */
@Component
public class TenantAdminSaml2AuthenticationConverter
        implements Converter<OpenSaml4AuthenticationProvider.ResponseToken, Saml2Authentication> {

    private final Converter<OpenSaml4AuthenticationProvider.ResponseToken, Saml2Authentication> delegate =
            OpenSaml4AuthenticationProvider.createDefaultResponseAuthenticationConverter();

    @Override
    public Saml2Authentication convert(OpenSaml4AuthenticationProvider.ResponseToken responseToken) {
        Saml2Authentication authentication = delegate.convert(responseToken);
        List<GrantedAuthority> authorities = new ArrayList<>(authentication.getAuthorities());
        authorities.add(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"));
        return new Saml2Authentication(
                (AuthenticatedPrincipal) authentication.getPrincipal(),
                authentication.getSaml2Response(),
                authorities
        );
    }
}
