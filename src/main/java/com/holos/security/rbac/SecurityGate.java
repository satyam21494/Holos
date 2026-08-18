package com.holos.security.rbac;

import com.holos.config.AgentProperties;
import org.springframework.stereotype.Component;

/**
 * Lets {@code @PreAuthorize} expressions (see {@link TenantAdminAuthorization}) respect
 * {@code agent.security.enabled=false} the same way every HTTP-level authorization rule in
 * {@code SecurityConfig} already does. Method security (Spring's {@code @PreAuthorize}) is a
 * separate layer from the HTTP filter chain's own {@code authorizeHttpRequests} -- it runs
 * regardless of what the filter chain decided, so without this bypass, local development and every
 * existing test running with security disabled would start failing with {@code 403} the moment any
 * controller gained a {@code @PreAuthorize} annotation, even though nothing about "security
 * disabled" changed.
 */
@Component("securityGate")
public class SecurityGate {

    private final AgentProperties properties;

    public SecurityGate(AgentProperties properties) {
        this.properties = properties;
    }

    public boolean disabled() {
        return !properties.getSecurity().isEnabled();
    }
}
