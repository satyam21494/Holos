package com.holos.sessions;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.domain.CallSession;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Guards the fix for the fabrication docs/dpdp-cert-in-readiness.md names as its top-priority
 * finding: {@code CallSessionRecord.apply()} used to hardcode {@code consentPrompted}/
 * {@code recordingConsentCaptured} to {@code true} unconditionally, regardless of whether either had
 * actually happened. These fields now derive from real {@link CallSession} state instead. */
class CallSessionRecordConsentTest {

    @Test
    void aSessionWhereConsentWasNeverDisclosedIsRecordedHonestlyAsNotPrompted() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        CallSessionRecord record = CallSessionRecord.from(session, CallSessionStatus.ACTIVE, null);

        assertThat(record.isRecordingConsentCaptured()).isFalse();
    }

    @Test
    void disclosingConsentWithoutTheCallEverConnectingDoesNotFabricateRecordingConsent() {
        // The disclosure was read to the caller, but they hung up before the media stream ever
        // connected -- consentPrompted should be true, recordingConsentCaptured must stay false.
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.markConsentDisclosed();

        CallSessionRecord record = CallSessionRecord.from(session, CallSessionStatus.COMPLETED, Instant.now());

        assertThat(record.isRecordingConsentCaptured()).isFalse();
    }

    @Test
    void aRealDisclosureFollowedByAConnectedCallIsRecordedAsRecordingConsentCaptured() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.markConsentDisclosed();
        session.markRecordingProceeded();

        CallSessionRecord record = CallSessionRecord.from(session, CallSessionStatus.ACTIVE, null);

        assertThat(record.isRecordingConsentCaptured()).isTrue();
    }

    @Test
    void onceCapturedItStaysCapturedAcrossLaterApplyCallsEvenIfThatSessionObjectDoesNotCarryTheFlag() {
        // Mirrors a session rebuilt from persistence, which does not carry consentDisclosed/
        // recordingProceeded through restore() -- see CallSession's own javadoc on why. The already-
        // persisted true must not regress back to false just because a later CallSession instance
        // representing the same call doesn't happen to have the flag set.
        CallSession firstSession = new CallSession("call-1", "+15551234567", "acme-bank");
        firstSession.markConsentDisclosed();
        firstSession.markRecordingProceeded();
        CallSessionRecord record = CallSessionRecord.from(firstSession, CallSessionStatus.ACTIVE, null);
        assertThat(record.isRecordingConsentCaptured()).isTrue();

        CallSession laterRestoredSession = new CallSession("call-1", "+15551234567", "acme-bank");
        record.apply(laterRestoredSession, CallSessionStatus.COMPLETED, Instant.now());

        assertThat(record.isRecordingConsentCaptured()).isTrue();
    }
}
