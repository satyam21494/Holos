package com.holos.sessions;

import com.holos.domain.CallSession;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.service.BankingVoiceAgentService;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallSummaryNoteService {
    private final CallSummaryNoteRepository notes; private final BankingVoiceAgentService calls; private final CallSessionRepository persistedCalls; private final EventPublisher events;
    public CallSummaryNoteService(CallSummaryNoteRepository notes, BankingVoiceAgentService calls, CallSessionRepository persistedCalls, EventPublisher events) { this.notes = notes; this.calls = calls; this.persistedCalls = persistedCalls; this.events = events; }
    public List<CallSummaryNote> list(String tenantId, String sessionId) { require(tenantId, sessionId); return notes.findByTenantIdAndSessionIdOrderByUpdatedAtDesc(tenantId, sessionId); }
    @Transactional public CallSummaryNote upsertSummary(String tenantId, String sessionId, SummaryRequest request) {
        CallSession session = require(tenantId, sessionId);
        CallSummaryNote note = notes.findFirstByTenantIdAndSessionIdAndSourceOrderByUpdatedAtDesc(tenantId, sessionId, CallSummarySource.AI)
                .orElseGet(() -> new CallSummaryNote(tenantId, sessionId, CallSummarySource.AI, request.summary(), request.outcome(), request.intent(), request.noteText(), request.author()));
        if (note.getUpdatedAt() != null) note.update(request.summary(), request.outcome(), request.intent(), request.noteText(), request.author());
        CallSummaryNote saved = notes.save(note);
        events.publish(DomainEvent.forTenant("CallSummaryUpdated", saved.getNoteId(), tenantId, Map.of("sessionId", sessionId, "author", request.author())));
        return saved;
    }
    @Transactional public CallSummaryNote addNote(String tenantId, String sessionId, SummaryRequest request) {
        require(tenantId, sessionId);
        CallSummaryNote saved = notes.save(new CallSummaryNote(tenantId, sessionId, CallSummarySource.OPERATOR, request.summary(), request.outcome(), request.intent(), request.noteText(), request.author()));
        events.publish(DomainEvent.forTenant("CallNoteAdded", saved.getNoteId(), tenantId, Map.of("sessionId", sessionId, "author", request.author())));
        return saved;
    }
    @Transactional public CallSummaryNote generate(String tenantId, String sessionId, String author) {
        CallSession session = require(tenantId, sessionId);
        String summary = "Intent " + session.getCurrentIntent() + "; verification " + session.getVerification() + "; escalation " + session.isEscalationRequired();
        return upsertSummary(tenantId, sessionId, new SummaryRequest(summary, session.isEscalationRequired() ? "ESCALATED" : "RESOLVED", session.getCurrentIntent().name(), session.memorySummary(), author == null ? "holos" : author));
    }
    private CallSession require(String tenantId, String sessionId) {
        return calls.findSession(sessionId).filter(s -> tenantId.equals(s.getTenantId()))
                .orElseGet(() -> persistedCalls.findBySessionIdAndTenantId(sessionId, tenantId)
                        .map(record -> record.toCallSession(null))
                        .orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId)));
    }
    public record SummaryRequest(String summary, String outcome, String intent, String noteText, String author) { }
}
