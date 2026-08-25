package com.holos.monitoring;

import com.holos.domain.CallSession;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.handoff.HandoffChannel;
import com.holos.handoff.HandoffResult;
import com.holos.handoff.HumanHandoffService;
import com.holos.service.BankingVoiceAgentService;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferOperationsService {
    private final BankingVoiceAgentService calls;
    private final HumanHandoffService handoff;
    private final SupervisorControlPort control;
    private final SupervisorActionRepository actions;
    private final EventPublisher events;
    public TransferOperationsService(BankingVoiceAgentService calls, HumanHandoffService handoff,
                                      SupervisorControlPort control, SupervisorActionRepository actions, EventPublisher events) {
        this.calls = calls; this.handoff = handoff; this.control = control; this.actions = actions; this.events = events;
    }
    @Transactional public TransferResponse transfer(String tenantId, String sessionId, TransferRequest request) {
        CallSession session = session(tenantId, sessionId);
        TransferMode mode = request.mode() == null ? TransferMode.ASSISTED : request.mode();
        session.transferToHuman(request.operatorUser());
        HandoffResult result = handoff.handOff(session, request.channel() == null ? HandoffChannel.PSTN : request.channel(), request.destination());
        SupervisorActionType type = mode == TransferMode.BLIND ? SupervisorActionType.BLIND_TRANSFER : SupervisorActionType.ASSISTED_TRANSFER;
        SupervisorAction action = actions.save(new SupervisorAction(tenantId, sessionId, type, request.operatorUser(), request.destination(), null,
                "handoff-provider", result.accepted() ? "ACCEPTED" : "REJECTED"));
        events.publish(DomainEvent.forTenant("CallTransferRequested", sessionId, tenantId,
                Map.of("mode", mode.name(), "accepted", Boolean.toString(result.accepted()))));
        return new TransferResponse(result.accepted(), result.providerReference(), result.message(), action.getActionId());
    }
    @Transactional public SupervisorAction control(String tenantId, String sessionId, SupervisorRequest request, SupervisorActionType type) {
        session(tenantId, sessionId);
        SupervisorControlResult result = control.send(tenantId, sessionId, request.operatorUser(), request.targetUser(), type, request.message());
        SupervisorAction action = actions.save(new SupervisorAction(tenantId, sessionId, type, request.operatorUser(), request.targetUser(), request.message(),
                control.providerName(), result.accepted() ? "ACCEPTED" : "REJECTED"));
        events.publish(DomainEvent.forTenant("Supervisor" + type.name().substring(0, 1) + type.name().substring(1).toLowerCase(), action.getActionId(), tenantId,
                Map.of("sessionId", sessionId, "status", action.getStatus())));
        return action;
    }
    public List<SupervisorAction> actions(String tenantId, String sessionId) { session(tenantId, sessionId); return actions.findByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId); }
    private CallSession session(String tenantId, String sessionId) { return calls.findSession(sessionId).filter(s -> tenantId.equals(s.getTenantId())).orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId)); }
    public enum TransferMode { BLIND, ASSISTED }
    public record TransferRequest(TransferMode mode, HandoffChannel channel, String destination, String operatorUser) { }
    public record SupervisorRequest(String operatorUser, String targetUser, String message) { }
    public record TransferResponse(boolean accepted, String providerReference, String message, String auditActionId) { }
}
