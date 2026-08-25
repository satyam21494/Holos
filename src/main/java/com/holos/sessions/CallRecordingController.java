package com.holos.sessions;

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
@RequestMapping("/api/v1/tenants/{tenantId}/calls/{sessionId}/recordings")
public class CallRecordingController {
    private final CallRecordingService service;
    public CallRecordingController(CallRecordingService service) { this.service = service; }
    @GetMapping public List<CallRecordingMetadata> list(@PathVariable String tenantId, @PathVariable String sessionId) { return service.list(tenantId, sessionId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CallRecordingMetadata ingest(@PathVariable String tenantId, @PathVariable String sessionId, @RequestBody CallRecordingService.RecordingCallback callback) { return service.ingest(tenantId, sessionId, callback); }
}
