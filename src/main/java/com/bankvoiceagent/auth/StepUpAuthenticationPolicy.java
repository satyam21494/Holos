package com.bankvoiceagent.auth;

import com.bankvoiceagent.config.CustomerAuthProperties;
import org.springframework.stereotype.Component;

@Component
public class StepUpAuthenticationPolicy {

    private final CustomerAuthProperties properties;

    public StepUpAuthenticationPolicy(CustomerAuthProperties properties) {
        this.properties = properties;
    }

    public AuthenticationMethod requiredMethod(
            CustomerIdentity identity,
            RiskAssessment risk
    ) {
        if (!identity.active()
                || identity.kycStatus() != KycStatus.VERIFIED
                || risk.level() == RiskLevel.HIGH
                || risk.level() == RiskLevel.UNKNOWN) {
            return AuthenticationMethod.HUMAN;
        }
        if (risk.level() == RiskLevel.MEDIUM && properties.isVoiceBiometricEnabled()) {
            return AuthenticationMethod.VOICE_BIOMETRIC;
        }
        return AuthenticationMethod.OTP;
    }
}
