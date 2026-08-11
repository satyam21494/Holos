package com.bankvoiceagent.auth;

import com.bankvoiceagent.config.CustomerAuthProperties;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import com.bankvoiceagent.observability.OperationalMetrics;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerAuthenticationService {

    private final CustomerAuthenticationRepository repository;
    private final CustomerIdentityClient identityClient;
    private final DeviceRiskClient riskClient;
    private final OtpServiceClient otpServiceClient;
    private final VoiceBiometricClient voiceBiometricClient;
    private final StepUpAuthenticationPolicy stepUpPolicy;
    private final CustomerAuthProperties properties;
    private final EventPublisher eventPublisher;
    private final OperationalMetrics operationalMetrics;

    @Autowired
    public CustomerAuthenticationService(
            CustomerAuthenticationRepository repository,
            CustomerIdentityClient identityClient,
            DeviceRiskClient riskClient,
            OtpServiceClient otpServiceClient,
            VoiceBiometricClient voiceBiometricClient,
            StepUpAuthenticationPolicy stepUpPolicy,
            CustomerAuthProperties properties,
            EventPublisher eventPublisher
    ) {
        this(
                repository,
                identityClient,
                riskClient,
                otpServiceClient,
                voiceBiometricClient,
                stepUpPolicy,
                properties,
                eventPublisher,
                null
        );
    }

    public CustomerAuthenticationService(
            CustomerAuthenticationRepository repository,
            CustomerIdentityClient identityClient,
            DeviceRiskClient riskClient,
            OtpServiceClient otpServiceClient,
            VoiceBiometricClient voiceBiometricClient,
            StepUpAuthenticationPolicy stepUpPolicy,
            CustomerAuthProperties properties,
            EventPublisher eventPublisher,
            OperationalMetrics operationalMetrics
    ) {
        this.repository = repository;
        this.identityClient = identityClient;
        this.riskClient = riskClient;
        this.otpServiceClient = otpServiceClient;
        this.voiceBiometricClient = voiceBiometricClient;
        this.stepUpPolicy = stepUpPolicy;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.operationalMetrics = operationalMetrics;
    }

    @Transactional
    public CustomerAuthenticationView start(
            String callSessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel
    ) {
        return repository.findByCallSessionId(callSessionId)
                .map(this::view)
                .orElseGet(() -> create(callSessionId, callerPhoneNumber, deviceId, channel));
    }

    @Transactional
    public CustomerAuthenticationView requestOtp(String authenticationId, String purpose) {
        CustomerAuthenticationSession session = activeSession(authenticationId);
        if (session.getStatus() == AuthenticationStatus.VERIFIED) {
            return view(session);
        }
        rejectTerminal(session);
        if (session.getStatus() == AuthenticationStatus.OTP_SENT
                && !session.isOtpExpired(Instant.now())) {
            return view(session);
        }
        OtpChallenge challenge = otpServiceClient.sendOtp(session.getCustomerId(), purpose);
        session.markOtpSent(challenge);
        publish("OtpChallengeCreated", session, Map.of(
                "status", session.getStatus().name(),
                "purpose", safePurpose(purpose)
        ));
        return view(session);
    }

    @Transactional
    public CustomerAuthenticationView verifyOtp(String authenticationId, String otpCode) {
        CustomerAuthenticationSession session = activeSession(authenticationId);
        if (session.getStatus() == AuthenticationStatus.VERIFIED) {
            return view(session);
        }
        if (otpCode == null || !otpCode.matches("\\d{6}")) {
            throw new CustomerAuthenticationException(
                    "INVALID_OTP_FORMAT",
                    "OTP must contain exactly six digits."
            );
        }
        if (session.getStatus() != AuthenticationStatus.OTP_SENT
                || session.getOtpChallengeId() == null) {
            throw new CustomerAuthenticationException(
                    "OTP_NOT_REQUESTED",
                    "Request an OTP challenge before verification."
            );
        }
        if (session.isOtpExpired(Instant.now())) {
            session.markExpired();
            publish("CustomerAuthenticationExpired", session, Map.of("method", "OTP"));
            return view(session);
        }

        boolean verified = otpServiceClient.verifyOtp(session.getOtpChallengeId(), otpCode);
        if (verified) {
            session.markVerified(AuthenticationMethod.OTP);
            publish("CustomerAuthenticated", session, Map.of("method", "OTP"));
        } else {
            boolean exhausted = session.getFailedAttempts() + 1 >= properties.getMaxAttempts();
            session.markFailedAttempt(exhausted);
            if (operationalMetrics != null) {
                operationalMetrics.recordVerificationFailure("otp", exhausted ? "max_attempts" : "invalid_code");
            }
            publish(
                    exhausted ? "CustomerAuthenticationFailed" : "OtpVerificationFailed",
                    session,
                    Map.of("method", "OTP", "attempts", session.getFailedAttempts())
            );
        }
        return view(session);
    }

    @Transactional
    public CustomerAuthenticationView verifyVoiceBiometric(
            String authenticationId,
            String assertionToken
    ) {
        CustomerAuthenticationSession session = activeSession(authenticationId);
        if (session.getStatus() == AuthenticationStatus.VERIFIED) {
            return view(session);
        }
        rejectTerminal(session);
        if (assertionToken == null || assertionToken.isBlank()) {
            throw new CustomerAuthenticationException(
                    "INVALID_BIOMETRIC_ASSERTION",
                    "A voice biometric assertion is required."
            );
        }
        VoiceBiometricResult result = voiceBiometricClient.verify(
                session.getCustomerId(),
                session.getCallSessionId(),
                assertionToken
        );
        if (result.matched()) {
            session.markVerified(AuthenticationMethod.VOICE_BIOMETRIC);
            publish("CustomerAuthenticated", session, Map.of("method", "VOICE_BIOMETRIC"));
        } else {
            boolean exhausted = session.getFailedAttempts() + 1 >= properties.getMaxAttempts();
            session.markFailedAttempt(exhausted);
            if (operationalMetrics != null) {
                operationalMetrics.recordVerificationFailure(
                        "voice_biometric",
                        exhausted ? "max_attempts" : safeCode(result.resultCode())
                );
            }
            publish(
                    exhausted ? "CustomerAuthenticationFailed" : "VoiceBiometricVerificationFailed",
                    session,
                    Map.of(
                            "method", "VOICE_BIOMETRIC",
                            "attempts", session.getFailedAttempts(),
                            "resultCode", safeCode(result.resultCode())
                    )
            );
        }
        return view(session);
    }

    @Transactional
    public boolean isVerified(
            String authenticationId,
            String customerId,
            String callSessionId
    ) {
        CustomerAuthenticationSession session = repository.findByAuthenticationId(authenticationId)
                .orElse(null);
        if (session == null) {
            return false;
        }
        if (session.isSessionExpired(Instant.now())) {
            expire(session);
            return false;
        }
        return session.isVerifiedFor(customerId, callSessionId, Instant.now());
    }

    @Transactional
    public CustomerAuthenticationView get(String authenticationId) {
        CustomerAuthenticationSession session = session(authenticationId);
        if (session.isSessionExpired(Instant.now())) {
            expire(session);
        }
        return view(session);
    }

    @Transactional
    public CustomerAuthenticationView getByCallSessionId(String callSessionId) {
        return repository.findByCallSessionId(callSessionId)
                .map(session -> {
                    if (session.isSessionExpired(Instant.now())) {
                        expire(session);
                    }
                    return view(session);
                })
                .orElseThrow(() -> new EntityNotFoundException(
                        "Authentication session not found for call: " + callSessionId
                ));
    }

    private CustomerAuthenticationView create(
            String callSessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel
    ) {
        CustomerIdentity identity = identityClient.lookupByCaller(callerPhoneNumber);
        RiskAssessment risk = riskClient.assess(
                identity.customerId(),
                callSessionId,
                deviceId == null ? "" : deviceId,
                channel == null ? "VOICE" : channel
        );
        AuthenticationMethod requiredMethod = stepUpPolicy.requiredMethod(identity, risk);
        CustomerAuthenticationSession session = repository.save(new CustomerAuthenticationSession(
                callSessionId,
                identity,
                risk,
                requiredMethod,
                Instant.now().plus(properties.getSessionTtl())
        ));
        publish("CustomerAuthenticationStarted", session, Map.of(
                "kycStatus", session.getKycStatus().name(),
                "riskLevel", session.getRiskLevel().name(),
                "requiredMethod", session.getRequiredMethod().name()
        ));
        if (requiredMethod == AuthenticationMethod.HUMAN) {
            publish("CustomerAuthenticationEscalated", session, Map.of(
                    "kycStatus", session.getKycStatus().name(),
                    "riskLevel", session.getRiskLevel().name()
            ));
        }
        return view(session);
    }

    private CustomerAuthenticationSession activeSession(String authenticationId) {
        CustomerAuthenticationSession session = session(authenticationId);
        if (session.isSessionExpired(Instant.now())) {
            throw new CustomerAuthenticationException(
                    "AUTHENTICATION_EXPIRED",
                    "Authentication session has expired."
            );
        }
        return session;
    }

    private CustomerAuthenticationSession session(String authenticationId) {
        return repository.findByAuthenticationId(authenticationId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Authentication session not found: " + authenticationId
                ));
    }

    private void rejectTerminal(CustomerAuthenticationSession session) {
        if (session.getStatus() == AuthenticationStatus.ESCALATED
                || session.getStatus() == AuthenticationStatus.FAILED
                || session.getStatus() == AuthenticationStatus.EXPIRED) {
            throw new CustomerAuthenticationException(
                    "STEP_UP_NOT_ALLOWED",
                    "Automated authentication is not allowed for this session."
            );
        }
    }

    private CustomerAuthenticationView view(CustomerAuthenticationSession session) {
        return CustomerAuthenticationView.from(session, properties.getMaxAttempts());
    }

    private void expire(CustomerAuthenticationSession session) {
        if (session.getStatus() == AuthenticationStatus.EXPIRED) {
            return;
        }
        session.markExpired();
        publish("CustomerAuthenticationExpired", session, Map.of(
                "requiredMethod", session.getRequiredMethod().name()
        ));
    }

    private void publish(
            String type,
            CustomerAuthenticationSession session,
            Map<String, ?> attributes
    ) {
        Map<String, String> safeAttributes = new LinkedHashMap<>();
        attributes.forEach((key, value) -> safeAttributes.put(key, String.valueOf(value)));
        eventPublisher.publish(DomainEvent.now(type, session.getAuthenticationId(), safeAttributes));
    }

    private String safePurpose(String purpose) {
        if (purpose == null || purpose.isBlank()) {
            return "ACCOUNT_ACCESS";
        }
        String sanitized = purpose.replaceAll("[^A-Za-z0-9_-]", "");
        if (sanitized.isBlank()) {
            return "ACCOUNT_ACCESS";
        }
        return sanitized.substring(0, Math.min(40, sanitized.length()));
    }

    private String safeCode(String code) {
        if (code == null || code.isBlank()) {
            return "UNSPECIFIED";
        }
        return code.replaceAll("[^A-Za-z0-9_-]", "");
    }
}
