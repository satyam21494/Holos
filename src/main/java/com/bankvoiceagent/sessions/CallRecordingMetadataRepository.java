package com.bankvoiceagent.sessions;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallRecordingMetadataRepository extends JpaRepository<CallRecordingMetadata, Long> {

    List<CallRecordingMetadata> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    long countByConsentCaptured(boolean consentCaptured);

    long countByEncryptedStorage(boolean encryptedStorage);

}
