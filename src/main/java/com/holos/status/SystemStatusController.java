package com.holos.status;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Deliberately unauthenticated ({@code SecurityConfig} permits it) -- a status page a tenant
 * checks specifically because something might be wrong must not require a working login to read,
 * the same reasoning {@code /api/v1/checkout}/{@code /api/v1/signup} already apply for "there's no
 * principal to authenticate as" cases; here the reason is different (a real principal may well
 * exist) but the conclusion -- this must work with no session -- is the same. */
@RestController
public class SystemStatusController {

    private final SystemStatusService statusService;

    public SystemStatusController(SystemStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping("/api/v1/status")
    public SystemStatusResponse status() {
        return statusService.publicStatus();
    }
}
