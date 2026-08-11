package com.bankvoiceagent.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "agent.customer-auth")
public class CustomerAuthProperties {

    @NotBlank
    @Pattern(regexp = "mock|http", message = "must be mock or http")
    private String provider = "mock";

    @NotNull
    private Duration sessionTtl = Duration.ofMinutes(10);

    @NotNull
    private Duration otpTtl = Duration.ofMinutes(3);

    @Min(1)
    @Max(5)
    private int maxAttempts = 3;

    private boolean voiceBiometricEnabled = true;

    @NotBlank
    @Pattern(regexp = "\\d{6}", message = "must contain exactly six digits")
    private String mockOtpCode = "654321";

    @NotBlank
    private String mockVoiceBiometricAssertion = "mock-voice-match";

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Duration getSessionTtl() {
        return sessionTtl;
    }

    public void setSessionTtl(Duration sessionTtl) {
        this.sessionTtl = sessionTtl;
    }

    public Duration getOtpTtl() {
        return otpTtl;
    }

    public void setOtpTtl(Duration otpTtl) {
        this.otpTtl = otpTtl;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public boolean isVoiceBiometricEnabled() {
        return voiceBiometricEnabled;
    }

    public void setVoiceBiometricEnabled(boolean voiceBiometricEnabled) {
        this.voiceBiometricEnabled = voiceBiometricEnabled;
    }

    public String getMockOtpCode() {
        return mockOtpCode;
    }

    public void setMockOtpCode(String mockOtpCode) {
        this.mockOtpCode = mockOtpCode;
    }

    public String getMockVoiceBiometricAssertion() {
        return mockVoiceBiometricAssertion;
    }

    public void setMockVoiceBiometricAssertion(String mockVoiceBiometricAssertion) {
        this.mockVoiceBiometricAssertion = mockVoiceBiometricAssertion;
    }
}
