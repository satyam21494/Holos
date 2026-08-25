package com.holos.provider.plivo;

import com.holos.service.BankingVoiceAgentService;
import org.springframework.stereotype.Component;

/**
 * Production {@link CallSessionOwnershipPort}, backed by the same in-memory-then-durable session
 * lookup {@code LiveCallMonitoringService} already uses for its own tenant-ownership check
 * ({@code BankingVoiceAgentService#findSession}) — one source of truth for "does this session belong
 * to this tenant," not a second implementation of the same lookup.
 */
@Component
public class BankingVoiceAgentCallSessionOwnershipPort implements CallSessionOwnershipPort {

    private final BankingVoiceAgentService bankingVoiceAgentService;

    public BankingVoiceAgentCallSessionOwnershipPort(BankingVoiceAgentService bankingVoiceAgentService) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
    }

    @Override
    public boolean belongsToTenant(String tenantId, String sessionId) {
        return bankingVoiceAgentService.findSession(sessionId)
                .map(session -> tenantId.equals(session.getTenantId()))
                .orElse(false);
    }
}
