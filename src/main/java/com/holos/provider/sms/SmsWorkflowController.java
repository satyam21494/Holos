package com.holos.provider.sms;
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
@RequestMapping("/api/v1/tenants/{tenantId}/sms-workflows")
public class SmsWorkflowController {
    private final SmsWorkflowService service;
    public SmsWorkflowController(SmsWorkflowService service) { this.service = service; }
    @GetMapping public List<SmsWorkflow> list(@PathVariable String tenantId) { return service.list(tenantId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public SmsWorkflow create(@PathVariable String tenantId, @RequestBody SmsWorkflowService.CreateWorkflowRequest request) { return service.create(tenantId, request); }
    @PostMapping("/{workflowId}/activate") public SmsWorkflow activate(@PathVariable String tenantId, @PathVariable String workflowId) { return service.activate(tenantId, workflowId); }
    @PostMapping("/{workflowId}/pause") public SmsWorkflow pause(@PathVariable String tenantId, @PathVariable String workflowId) { return service.pause(tenantId, workflowId); }
    @PostMapping("/{workflowId}/trigger") public SmsWorkflowExecution trigger(@PathVariable String tenantId, @PathVariable String workflowId, @RequestBody SmsWorkflowService.TriggerRequest request) { return service.trigger(tenantId, workflowId, request); }
    @PostMapping("/{workflowId}/abandoned-cart-events") public SmsWorkflowExecution abandonedCart(@PathVariable String tenantId, @PathVariable String workflowId, @RequestBody SmsWorkflowService.TriggerRequest request) { return service.trigger(tenantId, workflowId, request); }
    @GetMapping("/{workflowId}/executions") public List<SmsWorkflowExecution> executions(@PathVariable String tenantId, @PathVariable String workflowId) { return service.executions(tenantId, workflowId); }
}
