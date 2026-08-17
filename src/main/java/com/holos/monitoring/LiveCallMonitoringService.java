package com.holos.monitoring;

import com.holos.domain.CallSession;
import com.holos.service.BankingVoiceAgentService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped reads over in-progress calls — the "live" half of live call monitoring.
 * {@link BankingVoiceAgentService#findSession} already holds the only copy of a call's live state
 * that exists (in-memory while active, falling back to the durable row once persisted); this class
 * adds nothing to that state, only a tenant-ownership check and a narrower view of it.
 */
@Service
public class LiveCallMonitoringService {

    private final BankingVoiceAgentService bankingVoiceAgentService;

    public LiveCallMonitoringService(BankingVoiceAgentService bankingVoiceAgentService) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
    }

    /**
     * Filters by tenant before failing, so a call belonging to another tenant and a session id that
     * was never a real call at all are indistinguishable to the caller — the same natural-key
     * discipline every other tenant-scoped read in this codebase already applies.
     */
    public LiveCallView requireLiveCall(String tenantId, String sessionId) {
        CallSession session = bankingVoiceAgentService.findSession(sessionId)
                .filter(candidate -> candidate.getTenantId().equals(tenantId))
                .orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId));
        return LiveCallView.from(session);
    }
}
