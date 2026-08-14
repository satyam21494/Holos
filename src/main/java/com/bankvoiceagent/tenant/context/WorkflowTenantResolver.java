package com.bankvoiceagent.tenant.context;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.sessions.CallSessionPersistence;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Resolves the owning tenant for workflows whose REST contract is not tenant-pathed (the banking
 * routes predate multi-tenancy and are kept for backward compatibility).
 *
 * <p>Resolution order is trusted-first: the bound request tenant context, then the tenant recorded
 * on the originating call session. The tenant is never read from the request body, because a
 * caller-supplied tenant would let one tenant write rows attributed to another.
 */
@Component
public class WorkflowTenantResolver {

    private final AgentProperties properties;
    private final CallSessionPersistence callSessionPersistence;

    public WorkflowTenantResolver(
            AgentProperties properties,
            CallSessionPersistence callSessionPersistence
    ) {
        this.properties = properties;
        this.callSessionPersistence = callSessionPersistence;
    }

    public String resolve(String callSessionId) {
        Optional<TenantContext> bound = TenantContextHolder.current();
        if (bound.isPresent()) {
            return bound.get().tenantId();
        }

        if (callSessionId != null && !callSessionId.isBlank()) {
            Optional<String> sessionTenant = callSessionPersistence.findActive(callSessionId)
                    .map(CallSession::getTenantId)
                    .filter(tenantId -> tenantId != null && !tenantId.isBlank());
            if (sessionTenant.isPresent()) {
                return sessionTenant.get();
            }
        }

        if (properties.getSecurity().isEnabled()) {
            throw new TenantAccessDeniedException("Unable to establish the tenant for this workflow.");
        }
        return CallSession.DEFAULT_TENANT_ID;
    }
}
