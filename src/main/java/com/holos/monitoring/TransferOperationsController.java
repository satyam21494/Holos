package com.holos.monitoring;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/calls/{sessionId}/supervision")
public class TransferOperationsController {
    private final TransferOperationsService service;
    public TransferOperationsController(TransferOperationsService service) { this.service = service; }
    @PostMapping("/transfer") public TransferOperationsService.TransferResponse transfer(@PathVariable String tenantId, @PathVariable String sessionId,
                                                                                           @RequestBody TransferOperationsService.TransferRequest request) { return service.transfer(tenantId, sessionId, request); }
    @PostMapping("/whisper") public SupervisorAction whisper(@PathVariable String tenantId, @PathVariable String sessionId,
                                                               @RequestBody TransferOperationsService.SupervisorRequest request) { return service.control(tenantId, sessionId, request, SupervisorActionType.WHISPER); }
    @PostMapping("/coaching") public SupervisorAction coaching(@PathVariable String tenantId, @PathVariable String sessionId,
                                                                 @RequestBody TransferOperationsService.SupervisorRequest request) { return service.control(tenantId, sessionId, request, SupervisorActionType.COACHING); }
    @GetMapping("/actions") public List<SupervisorAction> actions(@PathVariable String tenantId, @PathVariable String sessionId) { return service.actions(tenantId, sessionId); }
}
