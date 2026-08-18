package com.holos.security.sso;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.security.saml2.provider.service.authentication.Saml2AuthenticatedPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The SSO login success landing page for this slice -- there is no separate tenant-admin frontend
 * yet, so this is both the manual "did my login work" check and the live-verification target this
 * feature is proved against, the same role a small confirmation endpoint has played for every other
 * provider integration this session.
 */
@RestController
public class SsoWhoAmIController {

    @GetMapping("/sso/whoami")
    public WhoAmIResponse whoAmI(Authentication authentication) {
        if (authentication instanceof OAuth2AuthenticationToken oauth2Token) {
            return new WhoAmIResponse(
                    "OIDC", oauth2Token.getAuthorizedClientRegistrationId(),
                    oauth2Token.getName(), authorityNames(authentication.getAuthorities())
            );
        }
        if (authentication instanceof Saml2Authentication saml2Authentication
                && saml2Authentication.getPrincipal() instanceof Saml2AuthenticatedPrincipal saml2Principal) {
            return new WhoAmIResponse(
                    "SAML", saml2Principal.getRelyingPartyRegistrationId(),
                    saml2Principal.getName(), authorityNames(authentication.getAuthorities())
            );
        }
        return new WhoAmIResponse("NONE", null, authentication == null ? null : authentication.getName(), List.of());
    }

    private List<String> authorityNames(java.util.Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().map(GrantedAuthority::getAuthority).toList();
    }

    public record WhoAmIResponse(String protocol, String tenantId, String subject, List<String> authorities) {
    }
}
