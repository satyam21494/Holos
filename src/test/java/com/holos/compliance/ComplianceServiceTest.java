package com.holos.compliance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.domain.CallSession;
import com.holos.sessions.CallRecordingMetadata;
import com.holos.sessions.CallRecordingMetadataRepository;
import com.holos.sessions.CallSessionRecord;
import com.holos.sessions.CallSessionRepository;
import com.holos.sessions.CallTranscriptEntryRepository;
import com.holos.sessions.DurableCallSessionPersistence;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Real repository writes throughout, the same "seed real, assert real" discipline this
 * codebase's other API/service tests already follow -- no test existed for
 * {@link ComplianceService} before this at all, unlike the rest of the compliance surface. */
@SpringBootTest
class ComplianceServiceTest {

    @Autowired
    private ComplianceService complianceService;

    @Autowired
    private DurableCallSessionPersistence persistence;

    @Autowired
    private CallSessionRepository sessionRepository;

    @Autowired
    private CallTranscriptEntryRepository transcriptRepository;

    @Autowired
    private CallRecordingMetadataRepository recordingRepository;

    @Test
    void requestExportReturnsTheRealSessionTranscriptAndRecordingsNotJustAnAcknowledgement() {
        CallSession session = new CallSession("compliance-export-1", "+15551234567");
        session.appendRedactedTranscript("customer", "Please block my card");
        session.appendRedactedTranscript("agent", "I sent a one-time code.");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());
        recordingRepository.save(new CallRecordingMetadata(
                "compliance-export-1", "TWILIO", "RE123", "s3://recordings/re123.wav", 42L, true));

        DataSubjectExportResponse export = complianceService.requestExport("compliance-export-1");

        assertThat(export.sessionId()).isEqualTo("compliance-export-1");
        assertThat(export.session().callerPhoneNumber()).isEqualTo("+15551234567");
        assertThat(export.transcript()).hasSize(2);
        assertThat(export.transcript().get(0).text()).isEqualTo("Please block my card");
        assertThat(export.recordings()).hasSize(1);
        assertThat(export.recordings().get(0).storageUri()).isEqualTo("s3://recordings/re123.wav");

        // Still marks the request, same as before this fix -- the compliance report's own
        // counters and any future SLA-timing audit depend on this surviving unchanged.
        CallSessionRecord record = sessionRepository.findBySessionId("compliance-export-1").orElseThrow();
        assertThat(record.getExportRequestedAt()).isNotNull();
    }

    @Test
    void requestExportForAnUnknownSessionThrowsRatherThanReturningAnEmptyExport() {
        assertThatThrownBy(() -> complianceService.requestExport("compliance-export-never-existed"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void requestDeletionActuallyRedactsTheTranscriptAndSessionPiiNotJustTimestampsThem() {
        CallSession session = new CallSession("compliance-deletion-1", "+15559998888");
        session.appendRedactedTranscript("customer", "My account number is 90019001");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());
        recordingRepository.save(new CallRecordingMetadata(
                "compliance-deletion-1", "TWILIO", "RE999", "s3://recordings/re999.wav", 10L, true));

        int affected = complianceService.requestDeletion("compliance-deletion-1");

        assertThat(affected).isEqualTo(3); // session + 1 transcript entry + 1 recording

        CallSessionRecord record = sessionRepository.findBySessionId("compliance-deletion-1").orElseThrow();
        assertThat(record.getCallerPhoneNumber()).isEqualTo("[DELETED]");
        assertThat(record.getCustomerId()).isEqualTo("[DELETED]");
        assertThat(record.getDeletionRequestedAt()).isNotNull();

        var entries = transcriptRepository.findBySessionIdOrderBySequenceNumberAsc("compliance-deletion-1");
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getRedactedText()).isEqualTo("[DELETED]");

        var recordings = recordingRepository.findBySessionIdOrderByCreatedAtDesc("compliance-deletion-1");
        assertThat(recordings).hasSize(1);
        assertThat(recordings.get(0).getStorageUri()).isNull();
    }

    @Test
    void requestDeletionRefusesAndRedactsNothingWhenTheSessionIsUnderLegalHold() {
        CallSession session = new CallSession("compliance-deletion-hold", "+15557776666");
        session.appendRedactedTranscript("customer", "This call is under a fraud investigation hold");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());
        complianceService.placeLegalHold("compliance-deletion-hold", "Fraud investigation in progress", "auditor-1");

        int affected = complianceService.requestDeletion("compliance-deletion-hold");

        assertThat(affected).isZero();
        CallSessionRecord afterAttempt = sessionRepository.findBySessionId("compliance-deletion-hold").orElseThrow();
        assertThat(afterAttempt.getCallerPhoneNumber()).isEqualTo("+15557776666");
        assertThat(afterAttempt.getDeletionRequestedAt()).isNull();
        var entries = transcriptRepository.findBySessionIdOrderBySequenceNumberAsc("compliance-deletion-hold");
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getRedactedText()).isEqualTo("This call is under a fraud investigation hold");
    }

    @Test
    void requestDeletionForAnUnknownSessionAffectsNothingRatherThanThrowing() {
        assertThat(complianceService.requestDeletion("compliance-deletion-never-existed")).isZero();
    }

    @Test
    void placingALegalHoldRecordsWhoWhenAndWhy() {
        CallSession session = new CallSession("compliance-hold-place", "+15551112222");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());

        CallSessionRecord held = complianceService.placeLegalHold(
                "compliance-hold-place", "Ongoing fraud investigation, case #4471", "auditor-priya");

        assertThat(held.isLegalHold()).isTrue();
        assertThat(held.getLegalHoldReason()).isEqualTo("Ongoing fraud investigation, case #4471");
        assertThat(held.getLegalHoldSetBy()).isEqualTo("auditor-priya");
        assertThat(held.getLegalHoldSetAt()).isNotNull();
    }

    @Test
    void releasingALegalHoldRecordsWhoAndWhenAndActuallyUnblocksDeletion() {
        CallSession session = new CallSession("compliance-hold-release", "+15553334444");
        session.appendRedactedTranscript("customer", "Case closed, no fraud found");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());
        complianceService.placeLegalHold("compliance-hold-release", "Fraud investigation", "auditor-priya");

        CallSessionRecord released = complianceService.releaseLegalHold("compliance-hold-release", "auditor-jordan");

        assertThat(released.isLegalHold()).isFalse();
        assertThat(released.getLegalHoldReleasedBy()).isEqualTo("auditor-jordan");
        assertThat(released.getLegalHoldReleasedAt()).isNotNull();
        // The reason/setBy/setAt from the original hold survive the release -- a real audit trail,
        // not a flag that forgets its own history the moment it flips back.
        assertThat(released.getLegalHoldReason()).isEqualTo("Fraud investigation");
        assertThat(released.getLegalHoldSetBy()).isEqualTo("auditor-priya");

        int affected = complianceService.requestDeletion("compliance-hold-release");
        assertThat(affected).isGreaterThan(0);
        CallSessionRecord deleted = sessionRepository.findBySessionId("compliance-hold-release").orElseThrow();
        assertThat(deleted.getCallerPhoneNumber()).isEqualTo("[DELETED]");
    }

    @Test
    void placingALegalHoldOnAnUnknownSessionThrows() {
        assertThatThrownBy(() -> complianceService.placeLegalHold("compliance-hold-never-existed", "reason", "actor"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void reportSaysCallRecordingCaptureIsNotImplementedSoAZeroCountCantBeMisreadAsACleanBaseline() {
        // No test seeds a CallRecordingMetadata row here on purpose -- the whole point of D4 is
        // that "0 recordings" alone can't be told apart from "recording isn't built." The report
        // has to say so explicitly rather than leaving that zero to be misread either way.
        assertThat(complianceService.report().callRecordingCaptureImplemented()).isFalse();
    }
}
