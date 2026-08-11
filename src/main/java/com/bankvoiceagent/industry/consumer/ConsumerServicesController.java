package com.bankvoiceagent.industry.consumer;

import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/tenants/{tenantId}/consumer-services/requests")
public class ConsumerServicesController {

    private final ConsumerServicesWorkflowService workflowService;

    public ConsumerServicesController(ConsumerServicesWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConsumerServiceRequestResponse create(
            @PathVariable String tenantId,
            @Valid @RequestBody ConsumerServiceRequestRequest request
    ) {
        return workflowService.create(tenantId, request);
    }

    @GetMapping
    public List<ConsumerServiceRequestResponse> list(@PathVariable String tenantId) {
        return workflowService.list(tenantId);
    }

    @GetMapping("/{requestId}")
    public ConsumerServiceRequestResponse get(
            @PathVariable String tenantId,
            @PathVariable String requestId
    ) {
        return workflowService.get(tenantId, requestId);
    }
}
