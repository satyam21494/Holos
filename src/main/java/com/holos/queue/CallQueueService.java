package com.holos.queue;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import jakarta.persistence.EntityNotFoundException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallQueueService {
    private final CallQueueRepository queues; private final CallQueueMemberRepository members;
    private final CallQueueEntryRepository entries; private final EventPublisher events;
    public CallQueueService(CallQueueRepository queues, CallQueueMemberRepository members,
                            CallQueueEntryRepository entries, EventPublisher events) {
        this.queues = queues; this.members = members; this.entries = entries; this.events = events;
    }
    public List<CallQueue> list(String tenantId) { return queues.findByTenantIdOrderByCreatedAtDesc(tenantId); }
    public List<CallQueueMember> members(String tenantId, String queueId) { requireQueue(tenantId, queueId); return members.findByTenantIdAndQueueId(tenantId, queueId); }
    public List<CallQueueEntry> entries(String tenantId, String queueId) { requireQueue(tenantId, queueId); return entries.findByTenantIdAndQueueIdOrderByEnqueuedAtAsc(tenantId, queueId); }
    @Transactional public CallQueue create(String tenantId, CreateQueueRequest request) {
        CallQueue queue = queues.save(new CallQueue(tenantId, request.name(), request.strategy(), request.maxWaitSeconds()));
        events.publish(DomainEvent.forTenant("CallQueueCreated", queue.getQueueId(), tenantId, Map.of("name", queue.getName())));
        return queue;
    }
    @Transactional public CallQueueMember addMember(String tenantId, String queueId, AddMemberRequest request) {
        requireQueue(tenantId, queueId);
        CallQueueMember member = members.save(new CallQueueMember(tenantId, queueId, request.userId(), request.teamName(), request.priority()));
        events.publish(DomainEvent.forTenant("CallQueueMemberAdded", member.getMemberId(), tenantId, Map.of("queueId", queueId, "userId", request.userId())));
        return member;
    }
    @Transactional public CallQueueEntry enqueue(String tenantId, String queueId, EnqueueRequest request) {
        CallQueue queue = requireQueue(tenantId, queueId);
        if (!queue.isActive()) throw new IllegalStateException("Call queue is not active: " + queueId);
        CallQueueEntry entry = entries.save(new CallQueueEntry(tenantId, queueId, request.sessionId(), request.priority()));
        events.publish(DomainEvent.forTenant("CallQueued", entry.getEntryId(), tenantId, Map.of("queueId", queueId, "sessionId", request.sessionId())));
        return entry;
    }
    @Transactional public CallQueueEntry assignNext(String tenantId, String queueId) {
        CallQueue queue = requireQueue(tenantId, queueId);
        if (!queue.isActive()) return null;
        List<CallQueueEntry> waiting = entries.findByTenantIdAndQueueIdAndEntryStatus(tenantId, queueId, QueueEntryStatus.WAITING);
        List<CallQueueMember> available = members.findByTenantIdAndQueueId(tenantId, queueId).stream()
                .filter(member -> member.getMemberStatus() == QueueMemberStatus.AVAILABLE).toList();
        if (waiting.isEmpty() || available.isEmpty()) return null;
        CallQueueEntry entry = waiting.stream().sorted(Comparator.comparingInt(CallQueueEntry::getPriority).reversed().thenComparing(CallQueueEntry::getEnqueuedAt)).findFirst().orElseThrow();
        Comparator<CallQueueMember> comparator = queue.getStrategy() == QueueStrategy.PRIORITY
                ? Comparator.comparingInt(CallQueueMember::getPriority).reversed()
                : Comparator.comparingInt(CallQueueMember::getActiveCalls).thenComparing(Comparator.comparingInt(CallQueueMember::getPriority).reversed());
        CallQueueMember member = available.stream().sorted(comparator).findFirst().orElseThrow();
        entry.offer(member.getUserId()); member.incrementActiveCalls(); entries.save(entry); members.save(member);
        events.publish(DomainEvent.forTenant("CallQueueOffered", entry.getEntryId(), tenantId, Map.of("userId", member.getUserId(), "queueId", queueId)));
        return entry;
    }
    @Transactional public CallQueueEntry accept(String tenantId, String entryId) { CallQueueEntry entry = requireEntry(tenantId, entryId); entry.accept(); events.publish(DomainEvent.forTenant("CallQueueAccepted", entryId, tenantId, Map.of("sessionId", entry.getSessionId()))); return entries.save(entry); }
    @Transactional public CallQueueEntry abandon(String tenantId, String entryId) {
        CallQueueEntry entry = requireEntry(tenantId, entryId);
        releaseMemberCapacity(tenantId, entry);
        entry.abandon();
        events.publish(DomainEvent.forTenant("CallQueueAbandoned", entryId, tenantId, Map.of("sessionId", entry.getSessionId())));
        return entries.save(entry);
    }
    @Transactional public CallQueueEntry complete(String tenantId, String entryId) {
        CallQueueEntry entry = requireEntry(tenantId, entryId);
        releaseMemberCapacity(tenantId, entry);
        entry.complete();
        events.publish(DomainEvent.forTenant("CallQueueEntryCompleted", entryId, tenantId, Map.of("sessionId", entry.getSessionId())));
        return entries.save(entry);
    }
    private void releaseMemberCapacity(String tenantId, CallQueueEntry entry) {
        if (entry.getAssignedUserId() == null || (entry.getEntryStatus() != QueueEntryStatus.OFFERED
                && entry.getEntryStatus() != QueueEntryStatus.CONNECTED)) return;
        members.findByTenantIdAndQueueId(tenantId, entry.getQueueId()).stream()
                .filter(member -> entry.getAssignedUserId().equals(member.getUserId()))
                .findFirst()
                .ifPresent(member -> { member.decrementActiveCalls(); members.save(member); });
    }
    private CallQueue requireQueue(String tenantId, String queueId) { return queues.findByTenantIdAndQueueId(tenantId, queueId).orElseThrow(() -> new EntityNotFoundException("Unknown call queue: " + queueId)); }
    private CallQueueEntry requireEntry(String tenantId, String entryId) { return entries.findByTenantIdAndEntryId(tenantId, entryId).orElseThrow(() -> new EntityNotFoundException("Unknown call queue entry: " + entryId)); }
    public record CreateQueueRequest(String name, QueueStrategy strategy, int maxWaitSeconds) { }
    public record AddMemberRequest(String userId, String teamName, int priority) { }
    public record EnqueueRequest(String sessionId, int priority) { }
}
