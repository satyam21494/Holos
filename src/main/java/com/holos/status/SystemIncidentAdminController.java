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
        SystemIncident incident = statusService.createIncident(request.title(), request.severity(), request.message(), createdBy);
        return statusService.toResponse(incident);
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
