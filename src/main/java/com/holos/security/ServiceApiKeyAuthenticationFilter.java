package com.holos.security;

import com.holos.apikey.ApiKeyLookup;
import com.holos.config.AgentProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class ServiceApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private final AgentProperties.Security security;
    private final ApiKeyLookup apiKeyLookup;

    public ServiceApiKeyAuthenticationFilter(AgentProperties.Security security, ApiKeyLookup apiKeyLookup) {
        this.security = security;
        this.apiKeyLookup = apiKeyLookup;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String providedKey = request.getHeader(security.getServiceApiKeyHeader());
        if (providedKey == null || providedKey.isBlank()
                || SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String boundTenantId = matchTenantBoundKey(providedKey);
        if (boundTenantId == null) {
            // Not a statically-configured (ops-provisioned) key -- check the self-serve,
            // DB-backed keys a tenant issues themselves through the API.
            boundTenantId = apiKeyLookup.resolveTenantId(providedKey).orElse(null);
        }
        if (boundTenantId != null) {
            // Tenant-bound integration credential: the tenant is derived from the credential itself.
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    new TenantApiKeyPrincipal(boundTenantId),
                    null,
                    List.of(
                            new SimpleGrantedAuthority("ROLE_INTEGRATION_SERVICE"),
                            new SimpleGrantedAuthority("ROLE_SERVICE")
                    )
            ));
            filterChain.doFilter(request, response);
            return;
        }

        String configuredKey = security.getServiceApiKey();
        if (configuredKey != null && !configuredKey.isBlank() && constantTimeEquals(configuredKey, providedKey)) {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    "service-api-key",
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_SERVICE"))
            ));
        }
        filterChain.doFilter(request, response);
    }

    private String matchTenantBoundKey(String providedKey) {
        for (Map.Entry<String, String> entry : security.getTenantApiKeys().entrySet()) {
            String configured = entry.getValue();
            if (configured != null && !configured.isBlank() && constantTimeEquals(configured, providedKey)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private boolean constantTimeEquals(String expected, String provided) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }
}
