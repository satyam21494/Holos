package com.holos.monitoring;

import com.holos.domain.CallSession;
import com.holos.sessions.CallSessionPersistence;
import com.holos.service.BankingVoiceAgentService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Tenant-scoped reads over in-progress calls — the "live" half of live call monitoring.
 * {@link BankingVoiceAgentService#findSession} already holds the only copy of a call's live state
 * that exists (in-memory while active, falling back to the durable row once persisted); this class
 * adds nothing to that state, only a tenant-ownership check and a narrower view of it.
 */
@Service
public class LiveCallMonitoringService {

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final CallSessionPersistence callSessionPersistence;

    public LiveCallMonitoringService(BankingVoiceAgentService bankingVoiceAgentService) {
        this(bankingVoiceAgentService, CallSessionPersistence.noop());
    }

    @Autowired
    public LiveCallMonitoringService(
            BankingVoiceAgentService bankingVoiceAgentService,
            CallSessionPersistence callSessionPersistence
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.callSessionPersistence = callSessionPersistence;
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

    public List<LiveCallView> liveCalls(String tenantId) {
        return bankingVoiceAgentService.activeSessionSnapshots().stream()
                .filter(snapshot -> tenantId.equals(snapshot.tenantId()))
                .map(snapshot -> bankingVoiceAgentService.findSession(snapshot.sessionId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(LiveCallView::from)
                .toList();
    }

    public LiveCallView takeover(String tenantId, String sessionId, String operator) {
        CallSession session = session(tenantId, sessionId);
        session.requestTakeover(operator);
        callSessionPersistence.saveActive(session);
        return LiveCallView.from(session);
    }

    public LiveCallView transfer(String tenantId, String sessionId, String operator) {
        CallSession session = session(tenantId, sessionId);
        session.transferToHuman(operator);
        callSessionPersistence.saveActive(session);
        return LiveCallView.from(session);
    }

    public LiveCallView accept(String tenantId, String sessionId, String operator) {
        CallSession session = session(tenantId, sessionId);
        session.acceptTakeover(operator);
        callSessionPersistence.saveActive(session);
        return LiveCallView.from(session);
    }

    public LiveCallView resume(String tenantId, String sessionId, String operator) {
        CallSession session = session(tenantId, sessionId);
        session.resumeAi(operator);
        callSessionPersistence.saveActive(session);
        return LiveCallView.from(session);
    }

    private CallSession session(String tenantId, String sessionId) {
        return bankingVoiceAgentService.findSession(sessionId)
                .filter(candidate -> candidate.getTenantId().equals(tenantId))
                .orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId));
    }
}
