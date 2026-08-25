package com.holos.telephony.stream;

import com.holos.security.rbac.TenantAdminAuthorization;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Tenant operator read API and trusted adapter handoff for stream lifecycle state. */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/telephony/streams")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class TelephonyStreamLifecycleController {

    private final TelephonyStreamLifecycleService service;

    public TelephonyStreamLifecycleController(TelephonyStreamLifecycleService service) {
        this.service = service;
    }

    @GetMapping
    public List<TelephonyStreamLifecycleResponse> list(
            @PathVariable String tenantId,
            @RequestParam(required = false) String sessionId
    ) {
        return service.list(tenantId, sessionId).stream()
                .map(TelephonyStreamLifecycleResponse::from)
                .toList();
    }

    @GetMapping("/{lifecycleId}")
    public TelephonyStreamLifecycleResponse get(
            @PathVariable String tenantId, @PathVariable String lifecycleId
    ) {
        return TelephonyStreamLifecycleResponse.from(service.get(tenantId, lifecycleId));
    }

    /** Used by an authenticated provider adapter or replay job, not by an untrusted browser. */
    @org.springframework.web.bind.annotation.PostMapping("/callbacks")
    public TelephonyStreamLifecycleResponse callback(
            @PathVariable String tenantId,
            @Valid @RequestBody RecordStreamLifecycleCallbackRequest request
    ) {
        return TelephonyStreamLifecycleResponse.from(service.callback(tenantId, request));
    }
}
