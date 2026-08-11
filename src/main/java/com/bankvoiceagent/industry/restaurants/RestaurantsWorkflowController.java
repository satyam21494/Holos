package com.bankvoiceagent.industry.restaurants;

import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.industry.workflow.IndustryWorkflowRequest;
import com.bankvoiceagent.industry.workflow.IndustryWorkflowResponse;
import com.bankvoiceagent.industry.workflow.IndustryWorkflowService;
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
@RequestMapping("/api/v1/tenants/{tenantId}/restaurants/requests")
public class RestaurantsWorkflowController {
    private final IndustryWorkflowService service;
    public RestaurantsWorkflowController(IndustryWorkflowService service) { this.service = service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public IndustryWorkflowResponse create(@PathVariable String tenantId, @Valid @RequestBody IndustryWorkflowRequest request) {
        return service.create(tenantId, IndustryType.RESTAURANTS, request);
    }
    @GetMapping
    public List<IndustryWorkflowResponse> list(@PathVariable String tenantId) {
        return service.list(tenantId, IndustryType.RESTAURANTS);
    }
    @GetMapping("/{requestId}")
    public IndustryWorkflowResponse get(@PathVariable String tenantId, @PathVariable String requestId) {
        return service.get(tenantId, IndustryType.RESTAURANTS, requestId);
    }
}
