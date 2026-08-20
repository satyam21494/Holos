package com.holos.onboarding;

import java.util.List;

public record OnboardingStatusResponse(
        List<OnboardingStepResponse> steps,
        int completedCount,
        int applicableCount
) {

    public static OnboardingStatusResponse from(List<OnboardingStepResponse> steps) {
        int applicable = (int) steps.stream().filter(OnboardingStepResponse::applicable).count();
        int completed = (int) steps.stream()
                .filter(OnboardingStepResponse::applicable)
                .filter(OnboardingStepResponse::complete)
                .count();
        return new OnboardingStatusResponse(steps, completed, applicable);
    }
}
