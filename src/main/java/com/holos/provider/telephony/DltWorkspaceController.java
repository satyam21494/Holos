package com.holos.provider.telephony;

import com.holos.provider.sms.SmsDelivery;
import com.holos.security.AuthenticatedActor;
import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import static com.holos.provider.telephony.DltWorkspaceDtos.*;

@RestController
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
@RequestMapping("/api/v1/tenants/{tenantId}/dlt-workspace")
public class DltWorkspaceController {
    private final DltWorkspaceService service;
    public DltWorkspaceController(DltWorkspaceService service) { this.service = service; }

    @PostMapping("/import")
    public TenantDltRegistrationResponse importExisting(@PathVariable String tenantId,
                                                         @RequestBody ImportRequest request,
                                                         Authentication authentication) {
        return service.importExisting(tenantId, request, actor(authentication));
    }
    @GetMapping("/draft") public Draft draft(@PathVariable String tenantId) { return service.draft(tenantId); }
    @PutMapping("/draft") public Draft saveDraft(@PathVariable String tenantId, @RequestBody DraftRequest request,
                                                  Authentication authentication) {
        return service.saveDraft(tenantId, request, actor(authentication));
    }
    @GetMapping("/resources/{type}") public List<Resource> resources(@PathVariable String tenantId,
                                                                      @PathVariable String type) {
        return service.resources(tenantId, type);
    }
    @PostMapping("/resources/{type}") public Resource create(@PathVariable String tenantId, @PathVariable String type,
                                                              @RequestBody ResourceRequest request,
                                                              Authentication authentication) {
        return service.createResource(tenantId, type, request, actor(authentication));
    }
    @PutMapping("/resources/{type}/{id}") public Resource update(@PathVariable String tenantId, @PathVariable String type,
                                                                  @PathVariable String id, @RequestBody ResourceRequest request,
                                                                  Authentication authentication) {
        return service.updateResource(tenantId, type, id, request, actor(authentication));
    }
    @PostMapping("/resources/{type}/{id}/transition") public Resource transition(
            @PathVariable String tenantId, @PathVariable String type, @PathVariable String id,
            @RequestBody TransitionRequest request, Authentication authentication) {
        return service.transition(tenantId, type, id, request, actor(authentication));
    }
    @GetMapping("/evidence") public List<Evidence> evidence(@PathVariable String tenantId) { return service.evidence(tenantId); }
    @PostMapping(path = "/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Evidence upload(@PathVariable String tenantId, @RequestParam String stepKey,
                           @RequestPart("file") MultipartFile file, Authentication authentication) {
        return service.upload(tenantId, stepKey, file, actor(authentication));
    }
    @GetMapping("/evidence/{id}/content") public ResponseEntity<byte[]> download(@PathVariable String tenantId,
                                                                                  @PathVariable String id,
                                                                                  Authentication authentication) {
        DltWorkspaceService.EvidenceDownload item = service.download(tenantId, id, actor(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(item.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(item.fileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(item.bytes());
    }
    @GetMapping("/reminders") public List<Reminder> reminders(@PathVariable String tenantId) { return service.reminders(tenantId); }
    @PostMapping("/reminders") public Reminder reminder(@PathVariable String tenantId, @RequestBody ReminderRequest request,
                                                         Authentication authentication) {
        return service.addReminder(tenantId, request, actor(authentication));
    }
    @PostMapping("/reminders/{id}/complete") public Reminder completeReminder(@PathVariable String tenantId,
                                                                               @PathVariable String id,
                                                                               Authentication authentication) {
        return service.completeReminder(tenantId, id, actor(authentication));
    }
    @PostMapping("/template-preview") public Preview preview(@PathVariable String tenantId,
                                                              @RequestBody PreviewRequest request) {
        return service.preview(tenantId, request);
    }
    @PostMapping("/readiness") public Readiness readiness(@PathVariable String tenantId,
                                                           @RequestBody ReadinessRequest request) {
        return service.readiness(tenantId, request);
    }
    @PostMapping("/test-message") public SmsDelivery testMessage(@PathVariable String tenantId,
                                                                  @RequestBody TestSendRequest request,
                                                                  Authentication authentication) {
        return service.testSend(tenantId, request, actor(authentication));
    }
    @GetMapping("/audit") public List<Audit> audit(@PathVariable String tenantId) { return service.audit(tenantId); }
    private String actor(Authentication authentication) {
        String actor = AuthenticatedActor.resolve(authentication, "security-disabled");
        return actor == null ? "unknown" : actor;
    }
}
