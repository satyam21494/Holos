package com.bankvoiceagent.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer-auth/sessions")
public class CustomerAuthenticationController {

    private final CustomerAuthenticationService authenticationService;

    public CustomerAuthenticationController(CustomerAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerAuthenticationView start(
            @Valid @RequestBody StartAuthenticationRequest request
    ) {
        return authenticationService.start(
                request.callSessionId(),
                request.callerPhoneNumber(),
                request.deviceId(),
                request.channel()
        );
    }

    @PostMapping("/{authenticationId}/otp/challenges")
    public CustomerAuthenticationView requestOtp(
            @PathVariable String authenticationId,
            @Valid @RequestBody OtpChallengeRequest request
    ) {
        return authenticationService.requestOtp(authenticationId, request.purpose());
    }

    @PostMapping("/{authenticationId}/otp/verifications")
    public CustomerAuthenticationView verifyOtp(
            @PathVariable String authenticationId,
            @Valid @RequestBody OtpVerificationRequest request
    ) {
        return authenticationService.verifyOtp(authenticationId, request.otpCode());
    }

    @PostMapping("/{authenticationId}/voice-biometric-verifications")
    public CustomerAuthenticationView verifyVoiceBiometric(
            @PathVariable String authenticationId,
            @Valid @RequestBody VoiceBiometricVerificationRequest request
    ) {
        return authenticationService.verifyVoiceBiometric(
                authenticationId,
                request.assertionToken()
        );
    }

    @GetMapping("/{authenticationId}")
    public CustomerAuthenticationView get(@PathVariable String authenticationId) {
        return authenticationService.get(authenticationId);
    }

    public record StartAuthenticationRequest(
            @NotBlank
            @Size(max = 120)
            String callSessionId,

            @NotBlank
            @Size(max = 40)
            String callerPhoneNumber,

            @Size(max = 160)
            String deviceId,

            @Size(max = 40)
            String channel
    ) {
    }

    public record OtpChallengeRequest(
            @NotBlank
            @Pattern(regexp = "[A-Z0-9_]{3,40}")
            String purpose
    ) {
    }

    public record OtpVerificationRequest(
            @NotBlank
            @Pattern(regexp = "\\d{6}", message = "otpCode must contain exactly six digits")
            String otpCode
    ) {
    }

    public record VoiceBiometricVerificationRequest(
            @NotBlank
            @Size(max = 4096)
            String assertionToken
    ) {
    }
}
