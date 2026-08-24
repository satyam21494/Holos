package com.holos.operations;

import com.holos.qa.RubricCriterion;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/qa/rubric-builder")
public class RubricBuilderController {
    private final RubricBuilderService service;
    public RubricBuilderController(RubricBuilderService service) { this.service = service; }
    public record RubricRequest(String name, String description, List<RubricCriterion> criteria, String actor, String note) {}
    public record PublishRequest(String versionId, String actor) {}
    public record QueueRequest(String sessionId, String rubricId) {}
    @PostMapping("/rubrics") @ResponseStatus(HttpStatus.CREATED) public RubricVersion create(@PathVariable String tenantId, @RequestBody RubricRequest request) { return service.create(tenantId, request.name(), request.description(), request.criteria(), request.actor()); }
    @GetMapping("/rubrics/{rubricId}/versions") public List<RubricVersion> versions(@PathVariable String tenantId, @PathVariable String rubricId) { return service.versions(tenantId, rubricId); }
    @PutMapping("/rubrics/{rubricId}/draft") public RubricVersion autosave(@PathVariable String tenantId, @PathVariable String rubricId, @RequestBody RubricRequest request) { return service.autosave(tenantId, rubricId, request.criteria(), request.note(), request.actor()); }
    @PostMapping("/rubrics/{rubricId}/publish") public RubricVersion publish(@PathVariable String tenantId, @PathVariable String rubricId, @RequestBody PublishRequest request) { return service.publish(tenantId, rubricId, request.versionId(), request.actor()); }
    @GetMapping("/rubrics/{rubricId}/audit") public List<RubricAudit> audit(@PathVariable String tenantId, @PathVariable String rubricId) { return service.audit(tenantId, rubricId); }
    @GetMapping("/reviewer-queue") public List<ReviewerQueueItem> reviewerQueue(@PathVariable String tenantId) { return service.reviewerQueue(tenantId); }
    @PostMapping("/reviewer-queue") @ResponseStatus(HttpStatus.CREATED) public ReviewerQueueItem enqueue(@PathVariable String tenantId, @RequestBody QueueRequest request) { return service.enqueue(tenantId, request.sessionId(), request.rubricId()); }
    @PostMapping("/reviewer-queue/{queueId}/claim") public ReviewerQueueItem claim(@PathVariable String tenantId, @PathVariable String queueId, @RequestParam(defaultValue = "reviewer") String actor) { return service.claim(tenantId, queueId, actor); }
    @PostMapping("/reviewer-queue/{queueId}/complete") public ReviewerQueueItem complete(@PathVariable String tenantId, @PathVariable String queueId, @RequestParam(defaultValue = "reviewer") String actor, @RequestBody(required = false) String notes) { return service.complete(tenantId, queueId, actor, notes); }
}
