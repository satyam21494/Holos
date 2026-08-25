package com.holos.queue;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/call-queues")
public class CallQueueController {
    private final CallQueueService service;
    public CallQueueController(CallQueueService service) { this.service = service; }
    @GetMapping public List<CallQueue> list(@PathVariable String tenantId) { return service.list(tenantId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CallQueue create(@PathVariable String tenantId, @RequestBody CallQueueService.CreateQueueRequest request) { return service.create(tenantId, request); }
    @GetMapping("/{queueId}/members") public List<CallQueueMember> members(@PathVariable String tenantId, @PathVariable String queueId) { return service.members(tenantId, queueId); }
    @PostMapping("/{queueId}/members") @ResponseStatus(HttpStatus.CREATED) public CallQueueMember addMember(@PathVariable String tenantId, @PathVariable String queueId, @RequestBody CallQueueService.AddMemberRequest request) { return service.addMember(tenantId, queueId, request); }
    @GetMapping("/{queueId}/entries") public List<CallQueueEntry> entries(@PathVariable String tenantId, @PathVariable String queueId) { return service.entries(tenantId, queueId); }
    @PostMapping("/{queueId}/entries") @ResponseStatus(HttpStatus.CREATED) public CallQueueEntry enqueue(@PathVariable String tenantId, @PathVariable String queueId, @RequestBody CallQueueService.EnqueueRequest request) { return service.enqueue(tenantId, queueId, request); }
    @PostMapping("/{queueId}/assign-next") public CallQueueEntry assignNext(@PathVariable String tenantId, @PathVariable String queueId) { return service.assignNext(tenantId, queueId); }
    @PostMapping("/entries/{entryId}/accept") public CallQueueEntry accept(@PathVariable String tenantId, @PathVariable String entryId) { return service.accept(tenantId, entryId); }
    @PostMapping("/entries/{entryId}/abandon") public CallQueueEntry abandon(@PathVariable String tenantId, @PathVariable String entryId) { return service.abandon(tenantId, entryId); }
    @PostMapping("/entries/{entryId}/complete") public CallQueueEntry complete(@PathVariable String tenantId, @PathVariable String entryId) { return service.complete(tenantId, entryId); }
}
