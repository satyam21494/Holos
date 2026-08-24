package com.holos.operations;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/contacts")
public class ContactController {
    private final ContactService service;
    public ContactController(ContactService service) { this.service = service; }
    public record ConsentRequest(ContactConsentStatus status, String source) {}
    public record DncRequest(DncStatus status) {}
    public record SegmentRequest(String name, String criteriaJson) {}
    public record MembersRequest(List<String> contactIds) {}
    @GetMapping public List<Contact> list(@PathVariable String tenantId, @RequestParam(required = false) ContactConsentStatus consent) { return service.list(tenantId, consent); }
    @PostMapping("/import") public ContactService.ImportResult importContacts(@PathVariable String tenantId, @RequestBody List<ContactService.ContactInput> inputs) { return service.importContacts(tenantId, inputs); }
    @PostMapping("/{contactId}/consent") public Contact consent(@PathVariable String tenantId, @PathVariable String contactId, @RequestBody ConsentRequest request) { return service.consent(tenantId, contactId, request.status(), request.source()); }
    @PostMapping("/{contactId}/dnc") public Contact dnc(@PathVariable String tenantId, @PathVariable String contactId, @RequestBody DncRequest request) { return service.dnc(tenantId, contactId, request.status()); }
    @GetMapping("/segments") public List<ContactSegment> segments(@PathVariable String tenantId) { return service.segments(tenantId); }
    @PostMapping("/segments") @ResponseStatus(HttpStatus.CREATED) public ContactSegment segment(@PathVariable String tenantId, @RequestBody SegmentRequest request) { return service.createSegment(tenantId, request.name(), request.criteriaJson()); }
    @PostMapping("/segments/{segmentId}/members") @ResponseStatus(HttpStatus.NO_CONTENT) public void members(@PathVariable String tenantId, @PathVariable String segmentId, @RequestBody MembersRequest request) { service.addToSegment(tenantId, segmentId, request.contactIds()); }
}
