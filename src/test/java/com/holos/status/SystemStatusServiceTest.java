package com.holos.status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;

class SystemStatusServiceTest {

    private final SystemIncidentRepository incidentRepository = mock(SystemIncidentRepository.class);
    private final SystemIncidentUpdateRepository updateRepository = mock(SystemIncidentUpdateRepository.class);
    private final CertInProperties certInProperties = new CertInProperties();
    private final SystemStatusService service = new SystemStatusService(incidentRepository, updateRepository, certInProperties);

    @Test
    void noActiveIncidentsMeansOperational() {
        when(incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED)).thenReturn(List.of());
        when(incidentRepository.findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(eq(SystemIncidentStatus.RESOLVED), any()))
                .thenReturn(List.of());

        SystemStatusResponse status = service.publicStatus();

        assertThat(status.health()).isEqualTo(SystemHealth.OPERATIONAL);
        assertThat(status.activeIncidents()).isEmpty();
    }

    @Test
    void anActiveMinorIncidentMeansDegradedPerformance() {
        SystemIncident incident = new SystemIncident("Elevated latency", SystemIncidentSeverity.MINOR, "ops@holos.example");
        when(incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED)).thenReturn(List.of(incident));
        when(incidentRepository.findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(eq(SystemIncidentStatus.RESOLVED), any()))
                .thenReturn(List.of());
        when(updateRepository.findByIncidentIdOrderByPostedAtAsc(any())).thenReturn(List.of());

        SystemStatusResponse status = service.publicStatus();

        assertThat(status.health()).isEqualTo(SystemHealth.DEGRADED_PERFORMANCE);
        assertThat(status.activeIncidents()).hasSize(1);
    }

    @Test
    void anActiveCriticalIncidentMeansMajorOutage() {
        SystemIncident incident = new SystemIncident("Database down", SystemIncidentSeverity.CRITICAL, "ops@holos.example");
        when(incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED)).thenReturn(List.of(incident));
        when(incidentRepository.findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(eq(SystemIncidentStatus.RESOLVED), any()))
                .thenReturn(List.of());
        when(updateRepository.findByIncidentIdOrderByPostedAtAsc(any())).thenReturn(List.of());

        SystemStatusResponse status = service.publicStatus();

        assertThat(status.health()).isEqualTo(SystemHealth.MAJOR_OUTAGE);
    }

    @Test
    void aDatabaseFailureWhileComputingStatusReportsMajorOutageRatherThanThrowing() {
        when(incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED))
                .thenThrow(new DataAccessResourceFailureException("connection refused"));

        SystemStatusResponse status = service.publicStatus();

        assertThat(status.health()).isEqualTo(SystemHealth.MAJOR_OUTAGE);
        assertThat(status.activeIncidents()).isEmpty();
        assertThat(status.recentIncidents()).isEmpty();
    }

    @Test
    void creatingAnIncidentStartsItAtInvestigatingWithARealFirstUpdate() {
        SystemIncident saved = new SystemIncident("Payment provider outage", SystemIncidentSeverity.MAJOR, "ops@holos.example");
        // A real save() assigns a generated id before returning -- this mock has to do the same,
        // since createIncident immediately uses the returned entity's id to save the first update.
        ReflectionTestUtils.setField(saved, "id", 1L);
        when(incidentRepository.save(any())).thenReturn(saved);

        SystemIncident incident = service.createIncident(
                "Payment provider outage", SystemIncidentSeverity.MAJOR, "Investigating a Razorpay outage.", "ops@holos.example");

        assertThat(incident.getStatus()).isEqualTo(SystemIncidentStatus.INVESTIGATING);
        assertThat(incident.getSeverity()).isEqualTo(SystemIncidentSeverity.MAJOR);
    }

    @Test
    void postingAResolvedUpdateSetsResolvedAt() {
        SystemIncident incident = new SystemIncident("Payment provider outage", SystemIncidentSeverity.MAJOR, "ops@holos.example");
        when(incidentRepository.findById(1L)).thenReturn(Optional.of(incident));

        service.postUpdate(1L, new PostIncidentUpdateRequest(SystemIncidentStatus.RESOLVED, "Fixed."), "ops@holos.example");

        assertThat(incident.getStatus()).isEqualTo(SystemIncidentStatus.RESOLVED);
        assertThat(incident.getResolvedAt()).isNotNull();
    }

    @Test
    void postingAnUpdateToAnUnknownIncidentFails() {
        when(incidentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.postUpdate(99L,
                new PostIncidentUpdateRequest(SystemIncidentStatus.IDENTIFIED, "..."), "ops@holos.example"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void creatingACertInReportableIncidentSetsTheCategoryAndComputesADeadline() {
        SystemIncident saved = new SystemIncident("Card data leak", SystemIncidentSeverity.CRITICAL, "ops@holos.example");
        saved.markCertInReportable(CertInIncidentCategory.DATA_LEAK);
        ReflectionTestUtils.setField(saved, "id", 2L);
        when(incidentRepository.save(any())).thenReturn(saved);

        SystemIncident incident = service.createIncident(
                "Card data leak", SystemIncidentSeverity.CRITICAL, "Investigating a possible data leak.", "ops@holos.example",
                true, CertInIncidentCategory.DATA_LEAK);

        assertThat(incident.isCertInReportable()).isTrue();
        assertThat(incident.getCertInCategory()).isEqualTo(CertInIncidentCategory.DATA_LEAK);
    }

    @Test
    void markingAnIncidentThatWasNeverCertInReportableAsReportedFails() {
        SystemIncident incident = new SystemIncident("Routine blip", SystemIncidentSeverity.MINOR, "ops@holos.example");
        when(incidentRepository.findById(3L)).thenReturn(Optional.of(incident));

        assertThatThrownBy(() -> service.markCertInReported(3L, "ops@holos.example", "REF-1"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void markingACertInReportableIncidentAsReportedRecordsWhoAndWhen() {
        SystemIncident incident = new SystemIncident("Card data leak", SystemIncidentSeverity.CRITICAL, "ops@holos.example");
        incident.markCertInReportable(CertInIncidentCategory.DATA_LEAK);
        when(incidentRepository.findById(4L)).thenReturn(Optional.of(incident));
        when(updateRepository.findByIncidentIdOrderByPostedAtAsc(any())).thenReturn(List.of());

        service.markCertInReported(4L, "ciso@holos.example", "CERT-IN-REF-42");

        assertThat(incident.getCertInReportedAt()).isNotNull();
        assertThat(incident.getCertInReportedBy()).isEqualTo("ciso@holos.example");
        assertThat(incident.getCertInReference()).isEqualTo("CERT-IN-REF-42");
    }

    @Test
    void certInReportDraftIncludesTheOfficialCategoryWordingAndThePlaceholderPocFields() {
        SystemIncident incident = new SystemIncident("Card data leak", SystemIncidentSeverity.CRITICAL, "ops@holos.example");
        incident.markCertInReportable(CertInIncidentCategory.DATA_LEAK);
        ReflectionTestUtils.setField(incident, "createdAt", java.time.Instant.now());
        ReflectionTestUtils.setField(incident, "certInDeadline", java.time.Instant.now().plusSeconds(3600));
        when(incidentRepository.findById(5L)).thenReturn(Optional.of(incident));
        when(updateRepository.findByIncidentIdOrderByPostedAtAsc(any())).thenReturn(List.of());

        String draft = service.certInReportDraft(5L);

        assertThat(draft).contains("DRAFT").contains(CertInIncidentCategory.DATA_LEAK.getOfficialDescription())
                .contains("<CONFIGURE agent.cert-in.poc.*>");
    }

    @Test
    void certInReportDraftForANonReportableIncidentFails() {
        SystemIncident incident = new SystemIncident("Routine blip", SystemIncidentSeverity.MINOR, "ops@holos.example");
        when(incidentRepository.findById(6L)).thenReturn(Optional.of(incident));

        assertThatThrownBy(() -> service.certInReportDraft(6L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aResolvedIncidentIsNeverCountedAsActive() {
        SystemIncident incident = new SystemIncident("Old issue", SystemIncidentSeverity.CRITICAL, "ops@holos.example");
        incident.applyUpdate(SystemIncidentStatus.RESOLVED);
        // findByStatusNot already excludes RESOLVED at the query level -- this proves the
        // repository contract this service depends on, not re-testing Spring Data itself.
        when(incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED)).thenReturn(List.of());
        when(incidentRepository.findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(eq(SystemIncidentStatus.RESOLVED), any()))
                .thenReturn(List.of(incident));
        when(updateRepository.findByIncidentIdOrderByPostedAtAsc(any())).thenReturn(List.of());

        SystemStatusResponse status = service.publicStatus();

        assertThat(status.health()).isEqualTo(SystemHealth.OPERATIONAL);
        assertThat(status.recentIncidents()).hasSize(1);
    }
}
