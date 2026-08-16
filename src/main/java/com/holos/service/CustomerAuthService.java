package com.holos.service;

import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationService;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.domain.CustomerVerification;
import org.springframework.stereotype.Service;

@Service
public class CustomerAuthService {

    private final CustomerAuthenticationService authenticationService;

    public CustomerAuthService(CustomerAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    public CustomerAuthenticationView startCallAuthentication(
            String callSessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel
    ) {
        return authenticationService.start(callSessionId, callerPhoneNumber, deviceId, channel);
    }

    public CustomerAuthenticationView requestOtp(String authenticationId, String purpose) {
        return authenticationService.requestOtp(authenticationId, purpose);
    }

    public CustomerAuthenticationView verifyOtp(String authenticationId, String otpCode) {
        return authenticationService.verifyOtp(authenticationId, otpCode);
    }

    public CustomerAuthenticationView verifyVoiceBiometric(
            String authenticationId,
            String assertionToken
    ) {
        return authenticationService.verifyVoiceBiometric(authenticationId, assertionToken);
    }

    public CustomerAuthenticationView get(String authenticationId) {
        return authenticationService.get(authenticationId);
    }

    public boolean isVerified(
            String authenticationId,
            String customerId,
            String callSessionId
    ) {
        return authenticationService.isVerified(authenticationId, customerId, callSessionId);
    }

    public CustomerVerification verificationState(CustomerAuthenticationView view) {
        return switch (view.status()) {
            case VERIFIED -> CustomerVerification.VERIFIED;
            case FAILED, ESCALATED, EXPIRED -> CustomerVerification.FAILED;
            case OTP_REQUIRED, OTP_SENT, BIOMETRIC_REQUIRED -> CustomerVerification.PHONE_MATCHED;
        };
    }

    public boolean requiresHuman(CustomerAuthenticationView view) {
        return view.status() == AuthenticationStatus.ESCALATED
                || view.status() == AuthenticationStatus.FAILED
                || view.status() == AuthenticationStatus.EXPIRED;
    }
}
