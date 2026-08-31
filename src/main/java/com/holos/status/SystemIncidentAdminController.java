package com.holos.status;

import com.holos.security.AuthenticatedActor;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Platform-level, not tenant-scoped (an incident affects every tenant the same way), the same
 * {@code /api/v1/admin/...} pattern {@code ComplianceController}/{@code BillingReconciliationController}
 * already use. {@code ADMIN}/{@code OPERATOR} can post incidents and updates -- the people actually
 * on call during an outage (see H1); {@code AUDITOR} can read the full history but not post,
 * mirroring the read-vs-write split {@code ComplianceController} already applies for its own
 * {@code ADMIN}/{@code AUDITOR} split.
 */
@RestController
@RequestMapping("/api/v1/admin/status/incidents")
public class SystemIncidentAdminController {

    private final SystemStatusService statusService;

    public SystemIncidentAdminController(SystemStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','AUDITOR')")
    public List<SystemIncidentResponse> list() {
        return statusService.listAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public SystemIncidentResponse create(@Valid @RequestBody CreateIncidentRequest request, Authentication authentication) {
        String createdBy = AuthenticatedActor.resolve(authentication, "unknown");
        SystemIncident incident = statusService.createIncident(request.title(), request.severity(), request.message(), createdBy,
                request.certInReportable(), request.certInCategory());
        return statusService.toResponse(incident);
    }

    /** D7: incidents past their 6-hour CERT-In deadline with no report filed yet. */
    @GetMapping("/cert-in/overdue")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','AUDITOR')")
    public List<SystemIncidentResponse> overdueCertInReports() {
        return statusService.overdueCertInReports();
    }

    /** D7: a draft report for a human to review, edit, and actually file with CERT-In via their
     * real channels -- there is no submission API to call automatically. */
    @GetMapping(value = "/{id}/cert-in/draft", produces = "text/plain")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public String certInReportDraft(@PathVariable Long id) {
        try {
            return statusService.certInReportDraft(id);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    /** D7: recorded only once a human has actually filed the report through CERT-In's real
     * channels (email/phone/fax) -- there is nothing for this endpoint to submit on its own. */
    @PostMapping("/{id}/cert-in/mark-reported")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public SystemIncidentResponse markCertInReported(
            @PathVariable Long id, @Valid @RequestBody MarkCertInReportedRequest request, Authentication authentication
    ) {
        try {
            String reportedBy = AuthenticatedActor.resolve(authentication, "unknown");
            return statusService.markCertInReported(id, reportedBy, request.reference());
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
    }

    @PostMapping("/{id}/updates")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public SystemIncidentResponse postUpdate(
            @PathVariable Long id, @Valid @RequestBody PostIncidentUpdateRequest request, Authentication authentication
    ) {
        try {
            String postedBy = AuthenticatedActor.resolve(authentication, "unknown");
            SystemIncident incident = statusService.postUpdate(id, request, postedBy);
            return statusService.toResponse(incident);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
