package com.holos.tenant.context;

import com.holos.config.AgentProperties;
import com.holos.security.TenantApiKeyPrincipal;
import com.holos.tenant.TenantOnboardingService;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.security.saml2.provider.service.authentication.Saml2AuthenticatedPrincipal;
import org.springframework.stereotype.Component;

/**
 * Establishes a trustworthy tenant context for a request.
 *
 * <p>The requested tenant id is treated as untrusted input: it is only ever used to select among
 * entitlements the authenticated principal already holds. Entitlement comes from a validated JWT
 * claim, a tenant-bound API credential, or an explicit platform-admin grant — never from the path,
 * body, or a header on its own. There is no default tenant: an unresolvable request fails closed.
 */
@Component
public class TenantAccessResolver {

    private static final String PLATFORM_ADMIN_AUTHORITY = "ROLE_PLATFORM_ADMIN";

    private final AgentProperties properties;
    private final TenantOnboardingService tenantOnboardingService;

    public TenantAccessResolver(
            AgentProperties properties,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.properties = properties;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    /**
     * Resolves the tenant context for a request that named a tenant (for example a
     * {@code /api/v1/tenants/{tenantId}/...} route).
     */
    public TenantContext resolve(String requestedTenantId) {
        String tenantId = normalize(requestedTenantId);
        if (tenantId == null) {
            throw new TenantAccessDeniedException("A tenant is required for this request.");
        }

        if (!properties.getSecurity().isEnabled()) {
            // Local development, demo, and tests. Production always runs with security enabled.
            return new TenantContext(tenantId, TenantAccessSource.SECURITY_DISABLED);
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new TenantAccessDeniedException("Authentication is required for tenant-scoped requests.");
        }

        if (hasAuthority(authentication.getAuthorities(), PLATFORM_ADMIN_AUTHORITY)) {
            tenantOnboardingService.requireActive(tenantId);
            return new TenantContext(tenantId, TenantAccessSource.PLATFORM_ADMIN);
        }

        if (authentication.getPrincipal() instanceof TenantApiKeyPrincipal principal) {
            if (!tenantId.equals(normalize(principal.tenantId()))) {
                throw new TenantAccessDeniedException("This credential is not entitled to the requested tenant.");
            }
            tenantOnboardingService.requireActive(tenantId);
            return new TenantContext(tenantId, TenantAccessSource.TENANT_API_KEY);
        }

        if (authentication.getPrincipal() instanceof Jwt jwt
                && claimedTenants(jwt).contains(tenantId)) {
            tenantOnboardingService.requireActive(tenantId);
            return new TenantContext(tenantId, TenantAccessSource.JWT_CLAIM);
        }

        // SSO (OIDC/SAML): the registration id an SSO login authenticated against IS the tenant id
        // -- TenantOidcClientRegistrationRepository/TenantSamlRelyingPartyRegistrationRepository
        // both key registrations by tenant id, so there is no separate claim to read here, only a
        // match to confirm.
        if (authentication instanceof OAuth2AuthenticationToken oauth2Token
                && tenantId.equals(normalize(oauth2Token.getAuthorizedClientRegistrationId()))) {
            tenantOnboardingService.requireActive(tenantId);
            return new TenantContext(tenantId, TenantAccessSource.SSO);
        }

        if (authentication instanceof Saml2Authentication saml2Authentication
                && saml2Authentication.getPrincipal() instanceof Saml2AuthenticatedPrincipal saml2Principal
                && tenantId.equals(normalize(saml2Principal.getRelyingPartyRegistrationId()))) {
            tenantOnboardingService.requireActive(tenantId);
            return new TenantContext(tenantId, TenantAccessSource.SSO);
        }

        throw new TenantAccessDeniedException("This principal is not entitled to the requested tenant.");
    }

    /**
     * Resolves tenant context for a trusted transport that carries its own tenant routing, such as a
     * signature-validated telephony webhook. The caller is responsible for having validated the
     * provider signature before calling this.
     */
    public TenantContext resolveTrustedRoute(String tenantId) {
        String normalized = normalize(tenantId);
        if (normalized == null) {
            throw new TenantAccessDeniedException("A tenant is required for this request.");
        }
        tenantOnboardingService.requireActive(normalized);
        return new TenantContext(normalized, TenantAccessSource.TRUSTED_ROUTE);
    }

    private List<String> claimedTenants(Jwt jwt) {
        Object claim = jwt.getClaim(properties.getSecurity().getJwtTenantClaim());
        if (claim instanceof Collection<?> values) {
            return values.stream().map(value -> normalize(String.valueOf(value))).filter(v -> v != null).toList();
        }
        if (claim instanceof String single) {
            String normalized = normalize(single);
            return normalized == null ? List.of() : List.of(normalized);
        }
        return List.of();
    }

    private boolean hasAuthority(Collection<? extends GrantedAuthority> authorities, String authority) {
        return authorities.stream().anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
