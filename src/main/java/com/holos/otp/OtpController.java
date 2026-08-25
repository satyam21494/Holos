package com.holos.otp;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/otp")
public class OtpController {
    private final MultiChannelOtpService service;
    public OtpController(MultiChannelOtpService service) { this.service = service; }
    @PostMapping("/challenges") @ResponseStatus(HttpStatus.CREATED)
    public OtpChallengeView issue(@PathVariable String tenantId, @RequestBody OtpChallengeRequest request) { return service.issue(tenantId, request); }
    @GetMapping("/challenges/{challengeId}")
    public OtpChallengeView get(@PathVariable String tenantId, @PathVariable String challengeId) { return service.get(tenantId, challengeId); }
    @PostMapping("/challenges/{challengeId}/verify")
    public OtpChallengeView verify(@PathVariable String tenantId, @PathVariable String challengeId, @RequestBody OtpVerifyRequest request) { return service.verify(tenantId, challengeId, request == null ? null : request.code()); }
}
