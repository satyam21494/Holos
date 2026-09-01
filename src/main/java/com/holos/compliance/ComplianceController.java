package com.holos.compliance;

import com.holos.dashboard.AdminActionAuditService;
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
    private final AdminActionAuditService adminActionAuditService;

    public ComplianceController(ComplianceService complianceService, AdminActionAuditService adminActionAuditService) {
        this.complianceService = complianceService;
        this.adminActionAuditService = adminActionAuditService;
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
        String actor = AuthenticatedActor.resolve(authentication, request.placedBy());
        LegalHoldResponse response = LegalHoldResponse.from(
                complianceService.placeLegalHold(sessionId, request.reason(), actor));
        adminActionAuditService.record(actor, "PLACE_LEGAL_HOLD", "CallSession", sessionId, request.reason());
        return response;
    }

    @DeleteMapping("/api/v1/admin/compliance/legal-hold")
    @PreAuthorize("hasRole('ADMIN')")
    public LegalHoldResponse releaseLegalHold(
            @RequestParam String sessionId,
            @RequestParam(defaultValue = "operator") String releasedBy,
            Authentication authentication
    ) {
        String actor = AuthenticatedActor.resolve(authentication, releasedBy);
        LegalHoldResponse response = LegalHoldResponse.from(complianceService.releaseLegalHold(sessionId, actor));
        adminActionAuditService.record(actor, "RELEASE_LEGAL_HOLD", "CallSession", sessionId, null);
        return response;
    }

    public record ComplianceRequestAccepted(String sessionId, String status, int affectedRows) {
    }
}
