package com.holos.otp;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.provider.sms.SmsSendResult;
import com.holos.provider.whatsapp.WhatsAppMessage;
import com.holos.provider.whatsapp.WhatsAppProviderPort;
import jakarta.persistence.EntityNotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MultiChannelOtpService {
    private final MultiChannelOtpChallengeRepository challenges;
    private final OtpDeliveryAttemptRepository deliveries;
    private final OtpFraudShieldService fraudShield;
    private final SmsProviderPort smsProvider;
    private final WhatsAppProviderPort whatsappProvider;
    private final OtpCodeGenerator codeGenerator;
    private final MultiChannelOtpProperties properties;
    private final EventPublisher events;

    public MultiChannelOtpService(MultiChannelOtpChallengeRepository challenges, OtpDeliveryAttemptRepository deliveries,
                                  OtpFraudShieldService fraudShield, SmsProviderPort smsProvider,
                                  WhatsAppProviderPort whatsappProvider, OtpCodeGenerator codeGenerator,
                                  MultiChannelOtpProperties properties, EventPublisher events) {
        this.challenges = challenges; this.deliveries = deliveries; this.fraudShield = fraudShield;
        this.smsProvider = smsProvider; this.whatsappProvider = whatsappProvider; this.codeGenerator = codeGenerator;
        this.properties = properties; this.events = events;
    }

    @Transactional
    public OtpChallengeView issue(String tenantId, OtpChallengeRequest request) {
        validateRequest(request);
        String phone = primaryPhone(request);
        String destinationHash = OtpSecurity.hash(phone, properties.getPepper());
        String code = codeGenerator.generate();
        if (code == null || !code.matches("\\d{6}")) throw new IllegalStateException("OTP generator must return six digits");
        MultiChannelOtpChallenge challenge = challenges.save(new MultiChannelOtpChallenge(
                tenantId, request.subjectId(), request.sessionId(), request.purpose().trim(),
                OtpSecurity.hash(code, properties.getPepper()), destinationHash, mask(phone),
                Instant.now().plus(properties.getChallengeTtl()), properties.getMaxAttempts(),
                properties.isAutofillEnabled()));

        boolean anyAccepted = false; boolean anyFailed = false; boolean anyBlocked = false;
        for (OtpChannel channel : distinctChannels(request.channels())) {
            String destination = destinationFor(channel, request);
            OtpDeliveryAttempt attempt = deliveries.save(new OtpDeliveryAttempt(challenge.getChallengeId(), tenantId, channel, mask(destination)));
            String channelDestinationHash = OtpSecurity.hash(destination, properties.getPepper());
            OtpFraudShieldService.Decision decision = fraudShield.checkIssue(tenantId, channelDestinationHash, channel);
            if (!decision.allowed()) { attempt.blocked(decision.reason()); deliveries.save(attempt); anyBlocked = true; continue; }
            try {
                if (channel == OtpChannel.SMS) {
                    SmsSendResult result = smsProvider.sendWithResult(new SmsMessage(tenantId, destination, smsBody(code)));
                    attempt.accepted(result.providerMessageId());
                } else {
                    String body = "Your Holos verification code is " + code + ". It expires shortly.";
                    whatsappProvider.sendWithResult(WhatsAppMessage.template(tenantId, destination,
                            properties.getWhatsappTemplateName(), "en", Map.of("code", code), body));
                    attempt.accepted(null);
                }
                anyAccepted = true;
            } catch (RuntimeException exception) { attempt.failed("PROVIDER_ERROR", exception.getMessage()); anyFailed = true; }
            deliveries.save(attempt);
        }
        challenge.deliveryResult(anyAccepted, anyFailed, anyBlocked);
        MultiChannelOtpChallenge saved = challenges.save(challenge);
        events.publish(DomainEvent.forTenant("OtpChallengeCreated", saved.getChallengeId(), tenantId,
                Map.of("purpose", saved.getPurpose(), "status", saved.getStatus().name(), "channels", distinctChannels(request.channels()).stream().map(Enum::name).sorted().toList().toString())));
        return view(saved);
    }

    @Transactional
    public OtpChallengeView verify(String tenantId, String challengeId, String code) {
        MultiChannelOtpChallenge challenge = require(tenantId, challengeId);
        if (code == null || !code.matches("\\d{6}")) throw new IllegalArgumentException("OTP code must contain exactly six digits");
        if (challenge.isExpired(Instant.now())) { challenge.expire(); challenges.save(challenge); throw new IllegalArgumentException("OTP challenge has expired"); }
        if (!challenge.canVerify()) throw new IllegalArgumentException("OTP challenge is not available for verification");
        boolean matches = MessageDigest.isEqual(
                OtpSecurity.hash(code, properties.getPepper()).getBytes(StandardCharsets.UTF_8),
                challenge.getSecretHash().getBytes(StandardCharsets.UTF_8));
        if (matches) {
            challenge.verify();
            events.publish(DomainEvent.forTenant("OtpVerified", challengeId, tenantId, Map.of("purpose", challenge.getPurpose())));
        } else {
            boolean locked = challenge.invalidAttempt();
            events.publish(DomainEvent.forTenant(locked ? "OtpLocked" : "OtpVerificationFailed", challengeId, tenantId,
                    Map.of("attempts", String.valueOf(challenge.getAttempts()))));
        }
        return view(challenges.save(challenge));
    }

    @Transactional(readOnly = true)
    public OtpChallengeView get(String tenantId, String challengeId) { return view(require(tenantId, challengeId)); }

    private OtpChallengeView view(MultiChannelOtpChallenge challenge) {
        List<OtpChallengeView.OtpDeliveryView> attempts = deliveries.findByChallengeIdOrderByCreatedAtAsc(challenge.getChallengeId()).stream()
                .map(a -> new OtpChallengeView.OtpDeliveryView(a.getChannel(), a.getMaskedDestination(), a.getStatus(), a.getProviderMessageId(), a.getErrorCode())).toList();
        return new OtpChallengeView(challenge.getChallengeId(), challenge.getPurpose(), challenge.getMaskedDestination(), challenge.getStatus(), challenge.getExpiresAt(), challenge.getAttempts(), challenge.getMaxAttempts(),
                new OtpAutofillMetadata(challenge.isAutofillEnabled(), "one-time-code", "numeric", properties.getAutofillOrigin(),
                        challenge.isAutofillEnabled() ? "Use your browser's SMS autofill when available" : "Autofill disabled"), attempts);
    }

    private MultiChannelOtpChallenge require(String tenantId, String id) { return challenges.findByChallengeIdAndTenantId(id, tenantId).orElseThrow(() -> new EntityNotFoundException("Unknown OTP challenge: " + id)); }
    private void validateRequest(OtpChallengeRequest request) { if (request == null || request.purpose() == null || request.purpose().isBlank()) throw new IllegalArgumentException("purpose is required"); if (request.channels() == null || request.channels().isEmpty()) throw new IllegalArgumentException("At least one OTP channel is required"); for (OtpChannel channel : distinctChannels(request.channels())) if (destinationFor(channel, request) == null || destinationFor(channel, request).isBlank()) throw new IllegalArgumentException(channel + " requires a destination"); }
    private List<OtpChannel> distinctChannels(List<OtpChannel> channels) { Set<OtpChannel> unique = new HashSet<>(channels); return new ArrayList<>(unique); }
    private String primaryPhone(OtpChallengeRequest request) { return request.phoneNumber() != null && !request.phoneNumber().isBlank() ? request.phoneNumber().trim() : request.whatsappNumber().trim(); }
    private String destinationFor(OtpChannel channel, OtpChallengeRequest request) { return (channel == OtpChannel.WHATSAPP && request.whatsappNumber() != null && !request.whatsappNumber().isBlank() ? request.whatsappNumber() : request.phoneNumber()); }
    private String smsBody(String code) { String body = properties.getSmsTemplate().replace("{code}", code).replace("{minutes}", String.valueOf(Math.max(1, properties.getChallengeTtl().toMinutes()))); if (properties.isAutofillEnabled() && properties.getAutofillOrigin() != null && !properties.getAutofillOrigin().isBlank()) body += "\n@" + properties.getAutofillOrigin().replaceFirst("^https?://", "") + " #" + code; return body; }
    private String mask(String value) { if (value == null || value.length() < 5) return "***"; return value.substring(0, Math.min(3, value.length() - 4)) + "••••" + value.substring(value.length() - 4); }
}
