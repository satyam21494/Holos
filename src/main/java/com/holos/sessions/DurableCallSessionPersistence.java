package com.holos.sessions;

import com.holos.domain.CallSession;
import com.holos.domain.CallSessionSnapshot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DurableCallSessionPersistence implements CallSessionPersistence {

    private static final Logger log = LoggerFactory.getLogger(DurableCallSessionPersistence.class);

    private final CallSessionRepository sessionRepository;
    private final CallTranscriptEntryRepository transcriptRepository;
    private final CallToolCallRepository toolCallRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean redisEnabled;
    private final String redisKeyPrefix;
    private final Duration redisTtl;
    private final Duration transcriptRetention;

    public DurableCallSessionPersistence(
            CallSessionRepository sessionRepository,
            CallTranscriptEntryRepository transcriptRepository,
            CallToolCallRepository toolCallRepository,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${agent.sessions.redis-enabled:false}") boolean redisEnabled,
            @Value("${agent.sessions.redis-key-prefix:bank-voice-agent:call-session:}") String redisKeyPrefix,
            @Value("${agent.sessions.redis-ttl:2h}") Duration redisTtl,
            @Value("${agent.compliance.transcript-retention:180d}") Duration transcriptRetention
    ) {
        this.sessionRepository = sessionRepository;
        this.transcriptRepository = transcriptRepository;
        this.toolCallRepository = toolCallRepository;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.redisEnabled = redisEnabled;
        this.redisKeyPrefix = redisKeyPrefix;
        this.redisTtl = redisTtl;
        this.transcriptRetention = transcriptRetention;
    }

    @Override
    @Transactional
    public void saveActive(CallSession session) {
        upsert(session, CallSessionStatus.ACTIVE, null);
        saveMissingTranscriptEntries(session);
        saveMissingToolCalls(session);
        writeRedis(session);
    }

    @Override
    @Transactional
    public void complete(CallSession session, Instant endedAt) {
        upsert(session, CallSessionStatus.COMPLETED, endedAt);
        saveMissingTranscriptEntries(session);
        saveMissingToolCalls(session);
        writeRedis(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CallSession> findActive(String sessionId) {
        return sessionRepository.findBySessionId(sessionId)
                .filter(record -> record.getStatus() == CallSessionStatus.ACTIVE)
                .map(record -> record.toCallSession(
                        readState(sessionId).orElseGet(() -> stateFromDatabase(sessionId)),
                        toolCallRepository.findBySessionIdOrderByStartedAtAsc(sessionId).stream()
                                .map(CallToolCallRecord::toLiveToolCall)
                                .toList()
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CallSessionSnapshot> activeSnapshots() {
        return sessionRepository.findByStatusOrderByStartedAtDesc(CallSessionStatus.ACTIVE)
                .stream()
                .map(CallSessionRecord::toSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CallSessionSnapshot> completedSnapshots(int limit) {
        return sessionRepository.findByStatusOrderByStartedAtDesc(
                        CallSessionStatus.COMPLETED,
                        PageRequest.of(0, Math.max(1, limit))
                )
                .stream()
                .map(CallSessionRecord::toSnapshot)
                .toList();
    }

    private void upsert(CallSession session, CallSessionStatus status, Instant endedAt) {
        CallSessionRecord record = sessionRepository.findBySessionId(session.getSessionId())
                .orElseGet(() -> CallSessionRecord.from(session, status, endedAt));
        record.apply(session, status, endedAt);
        record.applyRetentionUntil(session.getStartedAt().plus(transcriptRetention));
        sessionRepository.save(record);
    }

    private void saveMissingTranscriptEntries(CallSession session) {
        List<String> transcript = session.getRedactedTranscript();
        if (transcript.isEmpty()) {
            return;
        }
        // Fails fast, before any line is written, so a misconfigured deployment finds out from one
        // clear exception rather than a partially-written transcript and an opaque 500 buried
        // inside Hibernate's JpaSystemException -- the same reasoning
        // TenantTelephonyCredentialService already applies to EncryptedCredentialConverter.
        RedactedTextEncryptionConverter.ensureConfigured();
        int persisted = transcriptRepository.countBySessionId(session.getSessionId());
        for (int index = persisted; index < transcript.size(); index++) {
            String line = transcript.get(index);
            int separator = line.indexOf(": ");
            String speaker = separator > 0 ? line.substring(0, separator) : "unknown";
            String text = separator > 0 ? line.substring(separator + 2) : line;
            transcriptRepository.save(new CallTranscriptEntry(
                    session.getSessionId(),
                    index + 1,
                    speaker,
                    text,
                    session.getStartedAt().plus(transcriptRetention)
            ));
        }
    }

    private void saveMissingToolCalls(CallSession session) {
        session.getToolCalls().stream()
                .filter(toolCall -> !toolCallRepository.existsByToolCallId(toolCall.toolCallId()))
                .map(toolCall -> new CallToolCallRecord(session.getTenantId(), session.getSessionId(), toolCall))
                .forEach(toolCallRepository::save);
    }

    private void writeRedis(CallSession session) {
        if (!redisEnabled) {
            return;
        }
        try {
            PersistedCallSessionState state = new PersistedCallSessionState(
                    session.getRedactedTranscript(),
                    session.getMemoryFacts()
            );
            redisTemplate.opsForValue().set(redisKey(session.getSessionId()), objectMapper.writeValueAsString(state), redisTtl);
        } catch (JsonProcessingException | DataAccessException exception) {
            log.debug("Redis call-session cache write skipped sessionId={}", session.getSessionId(), exception);
        }
    }

    private Optional<PersistedCallSessionState> readState(String sessionId) {
        if (!redisEnabled) {
            return Optional.empty();
        }
        try {
            String json = redisTemplate.opsForValue().get(redisKey(sessionId));
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, PersistedCallSessionState.class));
        } catch (JsonProcessingException | DataAccessException exception) {
            log.debug("Redis call-session cache read skipped sessionId={}", sessionId, exception);
            return Optional.empty();
        }
    }

    private PersistedCallSessionState stateFromDatabase(String sessionId) {
        Set<String> transcript = new LinkedHashSet<>();
        transcriptRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId)
                .forEach(entry -> transcript.add(entry.getSpeaker() + ": " + entry.getRedactedText()));
        return new PersistedCallSessionState(List.copyOf(transcript), List.of());
    }

    private String redisKey(String sessionId) {
        return redisKeyPrefix + sessionId;
    }
}
