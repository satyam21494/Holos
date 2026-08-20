package com.holos.onboarding;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Backs the "Getting started" checklist on {@code /console} — see {@link OnboardingService} for
 * why every step here is computed, not tracked. */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/onboarding")
public class OnboardingController {

    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @GetMapping
    public OnboardingStatusResponse status(@PathVariable String tenantId) {
        return onboardingService.status(tenantId);
    }
}
