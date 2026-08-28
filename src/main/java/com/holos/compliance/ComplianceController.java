package com.holos.compliance;

import com.holos.security.AuthenticatedActor;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ComplianceController {

    private final ComplianceService complianceService;

    public ComplianceController(ComplianceService complianceService) {
        this.complianceService = complianceService;
    }

    @GetMapping("/api/v1/admin/compliance/report")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public ComplianceReport report() {
        return complianceService.report();
    }

    @PostMapping("/api/v1/admin/compliance/export-requests")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public DataSubjectExportResponse requestExport(@RequestParam String sessionId) {
        return complianceService.requestExport(sessionId);
    }

    @PostMapping("/api/v1/admin/compliance/deletion-requests")
    @PreAuthorize("hasRole('ADMIN')")
    public ComplianceRequestAccepted requestDeletion(@RequestParam String sessionId) {
        int affectedRows = complianceService.requestDeletion(sessionId);
        return new ComplianceRequestAccepted(sessionId, "DELETION_REQUEST_RECORDED", affectedRows);
    }

    /** {@code ADMIN} only, the same gate as {@code requestDeletion} -- placing a hold blocks a
     * data-subject's own deletion right, at least as consequential as fulfilling one. The actor is
     * always the real authenticated principal via {@link AuthenticatedActor}, never trusted from
     * the request body, for the same reason agent-version promotion already enforces this. */
    @PutMapping("/api/v1/admin/compliance/legal-hold")
    @PreAuthorize("hasRole('ADMIN')")
    public LegalHoldResponse placeLegalHold(
            @RequestParam String sessionId,
            @Valid @RequestBody PlaceLegalHoldRequest request,
            Authentication authentication
    ) {
        return LegalHoldResponse.from(complianceService.placeLegalHold(
                sessionId, request.reason(), AuthenticatedActor.resolve(authentication, request.placedBy())));
    }

    @DeleteMapping("/api/v1/admin/compliance/legal-hold")
    @PreAuthorize("hasRole('ADMIN')")
    public LegalHoldResponse releaseLegalHold(
            @RequestParam String sessionId,
            @RequestParam(defaultValue = "operator") String releasedBy,
            Authentication authentication
    ) {
        return LegalHoldResponse.from(complianceService.releaseLegalHold(
                sessionId, AuthenticatedActor.resolve(authentication, releasedBy)));
    }

    public record ComplianceRequestAccepted(String sessionId, String status, int affectedRows) {
    }
}
