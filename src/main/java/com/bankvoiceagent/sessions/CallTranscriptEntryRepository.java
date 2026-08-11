package com.bankvoiceagent.sessions;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CallTranscriptEntryRepository extends JpaRepository<CallTranscriptEntry, Long> {

    int countBySessionId(String sessionId);

    List<CallTranscriptEntry> findBySessionIdOrderBySequenceNumberAsc(String sessionId);

    long countByEncryptedStorage(boolean encryptedStorage);

    @Query("select count(entry) from CallTranscriptEntry entry where entry.retentionUntil is not null and entry.retentionUntil < CURRENT_TIMESTAMP")
    long countExpiredRetention();

}
