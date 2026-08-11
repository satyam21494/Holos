package com.bankvoiceagent.compliance;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
    public ComplianceRequestAccepted requestExport(@RequestParam String sessionId) {
        int affectedRows = complianceService.requestExport(sessionId);
        return new ComplianceRequestAccepted(sessionId, "EXPORT_REQUEST_RECORDED", affectedRows);
    }

    @PostMapping("/api/v1/admin/compliance/deletion-requests")
    @PreAuthorize("hasRole('ADMIN')")
    public ComplianceRequestAccepted requestDeletion(@RequestParam String sessionId) {
        int affectedRows = complianceService.requestDeletion(sessionId);
        return new ComplianceRequestAccepted(sessionId, "DELETION_REQUEST_RECORDED", affectedRows);
    }

    public record ComplianceRequestAccepted(String sessionId, String status, int affectedRows) {
    }
}
