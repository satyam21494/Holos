package com.holos.realtime;

import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for {@link ShadowRoutingRealtimeSessionClient}.
 *
 * <p>The rollout mechanism is a tenant allowlist, not a random-sampling percentage, and that is
 * deliberate. This platform's tenants are named distribution companies and banks, not anonymous
 * traffic — a discom is either in the pilot or it is not, and "why did this specific call take the
 * new path" needs a deterministic, auditable answer a config diff can show, not a coin flip a log
 * line has to explain after the fact.
 *
 * <p>An empty allowlist is the safe default: nobody is opted in, so selecting
 * {@code agent.realtime.provider=shadow} with nothing else configured behaves identically to using
 * {@code fallbackProvider} directly.
 */
@ConfigurationProperties(prefix = "agent.realtime.shadow-run")
public class ShadowRunProperties {

    /** Which provider a session on the shadow-run path actually gets: {@code mock}, {@code openai}, or {@code media-runtime}. */
    private String candidateProvider = "media-runtime";

    /** Which provider every other session keeps using, unchanged. */
    private String fallbackProvider = "mock";

    /** Tenant IDs opted into the candidate provider. Empty means nobody is opted in. */
    private Set<String> tenantAllowlist = new LinkedHashSet<>();

    public String getCandidateProvider() {
        return candidateProvider;
    }

    public void setCandidateProvider(String candidateProvider) {
        this.candidateProvider = candidateProvider;
    }

    public String getFallbackProvider() {
        return fallbackProvider;
    }

    public void setFallbackProvider(String fallbackProvider) {
        this.fallbackProvider = fallbackProvider;
    }

    public Set<String> getTenantAllowlist() {
        return tenantAllowlist;
    }

    public void setTenantAllowlist(Set<String> tenantAllowlist) {
        this.tenantAllowlist = tenantAllowlist == null ? new LinkedHashSet<>() : tenantAllowlist;
    }

    public boolean isOptedIn(String tenantId) {
        return tenantId != null && tenantAllowlist.contains(tenantId);
    }
}
