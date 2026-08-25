package com.holos.sessions;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/calls/{sessionId}/metadata")
public class SessionMetadataController {
    private final SessionMetadataService service;
    private final ObjectMapper objectMapper;

    public SessionMetadataController(SessionMetadataService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @PutMapping
    public SessionMetadataService.MetadataResponse upsert(@PathVariable String tenantId, @PathVariable String sessionId,
                                                           @RequestBody SessionMetadataService.MetadataRequest request) {
        return SessionMetadataService.MetadataResponse.from(service.upsert(tenantId, sessionId, request), objectMapper);
    }

    @GetMapping
    public SessionMetadataService.MetadataResponse get(@PathVariable String tenantId, @PathVariable String sessionId) {
        return SessionMetadataService.MetadataResponse.from(service.require(tenantId, sessionId), objectMapper);
    }
}
