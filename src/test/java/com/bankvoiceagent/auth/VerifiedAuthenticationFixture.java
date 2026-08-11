package com.bankvoiceagent.auth;

import com.bankvoiceagent.service.CustomerAuthService;

public final class VerifiedAuthenticationFixture {

    public static final String MOCK_OTP_CODE = "654321";

    private VerifiedAuthenticationFixture() {
    }

    public static CustomerAuthenticationView create(
            CustomerAuthService customerAuthService,
            String callSessionId,
            String callerPhoneNumber
    ) {
        CustomerAuthenticationView started = customerAuthService.startCallAuthentication(
                callSessionId,
                callerPhoneNumber,
                "test-device",
                "TEST"
        );
        CustomerAuthenticationView challenged = customerAuthService.requestOtp(
                started.authenticationId(),
                "TEST_WORKFLOW"
        );
        return customerAuthService.verifyOtp(challenged.authenticationId(), MOCK_OTP_CODE);
    }
}
