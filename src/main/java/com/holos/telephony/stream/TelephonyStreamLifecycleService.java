package com.holos.telephony.stream;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.voice.VoiceProvider;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Normalises WebSocket and provider callbacks into durable, auditable stream lifecycle state. */
@Service
public class TelephonyStreamLifecycleService {

    private final TelephonyStreamLifecycleRepository repository;
    private final EventPublisher eventPublisher;
    /** Self-reference via the Spring proxy, not {@code this} — see {@link #retrying} for why. */
    private final ObjectProvider<TelephonyStreamLifecycleService> self;

    public TelephonyStreamLifecycleService(
            TelephonyStreamLifecycleRepository repository,
            EventPublisher eventPublisher,
            ObjectProvider<TelephonyStreamLifecycleService> self
    ) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.self = self;
    }

    public TelephonyStreamLifecycle started(
            String tenantId,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            Instant occurredAt,
            String providerEventId
    ) {
        return retrying(() -> self.getObject().applyTransition(tenantId, sessionId, provider, streamId,
                StreamLifecycleStatus.STARTED, null, null, occurredAt, providerEventId));
    }

    public TelephonyStreamLifecycle stopped(
            String tenantId,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            Long durationMillis,
            String reason,
            Instant occurredAt,
            String providerEventId
    ) {
        return retrying(() -> self.getObject().applyTransition(tenantId, sessionId, provider, streamId,
                StreamLifecycleStatus.STOPPED, durationMillis, reason, occurredAt, providerEventId));
    }

    public TelephonyStreamLifecycle failed(
            String tenantId,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            Long durationMillis,
            String reason,
            Instant occurredAt,
            String providerEventId
    ) {
        return retrying(() -> self.getObject().applyTransition(tenantId, sessionId, provider, streamId,
                StreamLifecycleStatus.FAILED, durationMillis, reason, occurredAt, providerEventId));
    }

    public TelephonyStreamLifecycle callback(String tenantId, RecordStreamLifecycleCallbackRequest request) {
        Objects.requireNonNull(request, "request");
        return retrying(() -> self.getObject().applyTransition(
                tenantId,
                request.sessionId().trim(),
                request.provider(),
                request.streamId().trim(),
                request.status(),
                request.durationMillis(),
                request.reason(),
                request.occurredAt() == null ? Instant.now() : request.occurredAt(),
                request.providerEventId()
        ));
    }

    /**
     * Retries {@code attempt} exactly once if it fails on the unique-constraint race two
     * concurrent callbacks can hit when both see "no existing row" for a brand-new stream and both
     * try to insert one — see the L1 finding in docs/post-pr60-production-readiness-review.md. Goes
     * through the Spring proxy ({@link #self}, not {@code this}) for both the original attempt and
     * the retry, so each runs in its own genuinely fresh transaction and persistence context —
     * calling {@code this.applyTransition(...)} directly would be self-invocation, which bypasses
     * the {@code @Transactional} proxy entirely and would retry inside the same (potentially
     * flush-corrupted) transaction the failed insert just ran in.
     */
    private TelephonyStreamLifecycle retrying(java.util.function.Supplier<TelephonyStreamLifecycle> attempt) {
        try {
            return attempt.get();
        } catch (DataIntegrityViolationException raceLostToConcurrentInsert) {
            return attempt.get();
        }
    }

    /** Applies a provider webhook to an already-known stream without trusting a tenant id from it.
     * Not itself {@code @Transactional}: {@link #callback} already establishes its own (retryable)
     * transaction, and wrapping this in one too would nest it inside via REQUIRED propagation,
     * defeating {@link #retrying}'s fresh-transaction-per-attempt guarantee. */
    public TelephonyStreamLifecycle providerCallback(RecordStreamLifecycleCallbackRequest request) {
        Objects.requireNonNull(request, "request");
        TelephonyStreamLifecycle lifecycle = repository.findByProviderAndStreamId(
                        request.provider(), request.streamId().trim())
                .or(() -> repository.findTopByProviderAndSessionIdOrderByUpdatedAtDesc(
                        request.provider(), request.sessionId().trim()))
                .orElseThrow(() -> new IllegalArgumentException("No stream is registered for this provider callback."));
        return callback(lifecycle.getTenantId(), request);
    }

    public List<TelephonyStreamLifecycle> list(String tenantId, String sessionId) {
        requireTenant(tenantId);
        if (sessionId == null || sessionId.isBlank()) {
            return repository.findByTenantIdOrderByLastEventAtDesc(tenantId);
        }
        return repository.findByTenantIdAndSessionIdOrderByLastEventAtDesc(tenantId, sessionId.trim());
    }

    public TelephonyStreamLifecycle get(String tenantId, String lifecycleId) {
        requireTenant(tenantId);
        return repository.findByTenantIdOrderByLastEventAtDesc(tenantId).stream()
                .filter(item -> item.getLifecycleId().equals(lifecycleId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Stream lifecycle was not found for this tenant."));
    }

    public Optional<TelephonyStreamLifecycle> latest(String tenantId, String sessionId) {
        requireTenant(tenantId);
        return repository.findByTenantIdAndSessionIdOrderByLastEventAtDesc(tenantId, sessionId).stream().findFirst();
    }

    public Optional<TelephonyStreamLifecycle> find(
            String tenantId, VoiceProvider provider, String streamId
    ) {
        requireTenant(tenantId);
        Objects.requireNonNull(provider, "provider");
        requireText(streamId, "streamId");
        return repository.findByTenantIdAndProviderAndStreamId(tenantId, provider, streamId.trim());
    }

    /** {@code public} (not {@code private}) purely so {@link #retrying} can call it through the
     * Spring proxy via {@link #self} rather than via {@code this} — see that method's own javadoc.
     * Not meant to be called directly by anything outside this class. */
    @Transactional
    public TelephonyStreamLifecycle applyTransition(
            String tenantId,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            StreamLifecycleStatus nextStatus,
            Long durationMillis,
            String reason,
            Instant occurredAt,
            String providerEventId
    ) {
        requireTenant(tenantId);
        requireText(sessionId, "sessionId");
        requireText(streamId, "streamId");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(nextStatus, "nextStatus");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (durationMillis != null && durationMillis < 0) {
            throw new IllegalArgumentException("durationMillis cannot be negative.");
        }

        String cleanEventId = clean(providerEventId);
        if (cleanEventId != null) {
            Optional<TelephonyStreamLifecycle> duplicate = repository.findByTenantIdAndProviderEventId(
                    tenantId, cleanEventId);
            if (duplicate.isPresent()) {
                return duplicate.get();
            }
        }
        Optional<TelephonyStreamLifecycle> existing = repository.findByTenantIdAndProviderAndStreamId(
                tenantId, provider, streamId.trim());
        TelephonyStreamLifecycle lifecycle = existing.orElseGet(() -> new TelephonyStreamLifecycle(
                tenantId, sessionId.trim(), provider, streamId.trim(), nextStatus, occurredAt,
                durationMillis, reason, cleanEventId
        ));
        // A brand-new row always publishes. For an existing one, both facts matter and neither
        // alone is enough: applyCallback's own return value — now actually consulted, closing the
        // L3 finding in docs/post-pr60-production-readiness-review.md — says whether the callback
        // was applied at all (false when a terminal stream was asked to move to a *different*
        // status); the before/after comparison says whether the status value actually changed
        // (false on an idempotent same-status resend, which applyCallback still "applies" —
        // updating callbackCount/lastEventAt — without that being a transition worth publishing).
        // A rejected callback can never have changed the status, so this is redundant today, but
        // it stops being redundant the moment applyCallback's own blocked-cases logic changes.
        boolean shouldPublish;
        if (existing.isEmpty()) {
            shouldPublish = true;
        } else {
            StreamLifecycleStatus previous = lifecycle.getStatus();
            boolean applied = lifecycle.applyCallback(nextStatus, occurredAt, durationMillis, reason, cleanEventId);
            shouldPublish = applied && previous != lifecycle.getStatus();
        }
        TelephonyStreamLifecycle saved = repository.save(lifecycle);
        if (shouldPublish) {
            publish(saved, nextStatus, reason);
        }
        return saved;
    }

    private void publish(TelephonyStreamLifecycle lifecycle, StreamLifecycleStatus status, String callbackReason) {
        Map<String, String> payload = new HashMap<>();
        payload.put("sessionId", lifecycle.getSessionId());
        payload.put("provider", lifecycle.getProvider().name());
        payload.put("streamId", lifecycle.getStreamId());
        payload.put("status", status.name());
        payload.put("startedAt", String.valueOf(lifecycle.getStartedAt()));
        payload.put("endedAt", String.valueOf(lifecycle.getEndedAt()));
        if (lifecycle.getDurationMillis() != null) {
            payload.put("durationMillis", lifecycle.getDurationMillis().toString());
        }
        String safeReason = clean(callbackReason);
        if (safeReason != null) {
            payload.put("reason", safeReason);
        }
        eventPublisher.publish(DomainEvent.forTenant(
                "VoiceStream" + status.name().charAt(0) + status.name().substring(1).toLowerCase(),
                lifecycle.getLifecycleId(), lifecycle.getTenantId(), payload
        ));
    }

    private void requireTenant(String tenantId) {
        requireText(tenantId, "tenantId");
    }

    private void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required.");
        }
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.substring(0, Math.min(500, trimmed.length()));
    }
}
