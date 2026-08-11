package com.bankvoiceagent.voice;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TwilioDemoCallService {

    private static final String E164_PATTERN = "^\\+[1-9]\\d{7,14}$";

    private final AgentProperties properties;
    private final TwilioOutboundCallClient outboundCallClient;
    private final EventPublisher eventPublisher;

    public TwilioDemoCallService(
            AgentProperties properties,
            TwilioOutboundCallClient outboundCallClient,
            EventPublisher eventPublisher
    ) {
        this.properties = properties;
        this.outboundCallClient = outboundCallClient;
        this.eventPublisher = eventPublisher;
    }

    public DemoCallResponse startDemoCall(DemoCallRequest request) {
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        String toNumber = request != null && request.toNumber() != null && !request.toNumber().isBlank()
                ? request.toNumber().trim()
                : twilio.getDemoToNumber();
        validateConfig(twilio, toNumber);

        String inboundUrl = properties.getPublicBaseUrl() + twilio.getInboundPath();
        String statusCallbackUrl = properties.getPublicBaseUrl() + twilio.getStatusCallbackPath();
        TwilioOutboundCallResult result = outboundCallClient.createCall(new TwilioOutboundCallCommand(
                twilio.getAccountSid(),
                twilio.getAuthToken(),
                twilio.getFromNumber(),
                toNumber,
                inboundUrl,
                statusCallbackUrl
        ));

        eventPublisher.publish(DomainEvent.now(
                "DemoOutboundCallStarted",
                result.callSid(),
                Map.of(
                        "provider", VoiceProvider.TWILIO.name(),
                        "fromNumber", maskPhone(twilio.getFromNumber()),
                        "toNumber", maskPhone(toNumber),
                        "status", result.status(),
                        "webhookUrl", inboundUrl
                )
        ));

        return new DemoCallResponse(
                VoiceProvider.TWILIO.name(),
                result.callSid(),
                result.status(),
                twilio.getFromNumber(),
                toNumber,
                inboundUrl
        );
    }

    private void validateConfig(AgentProperties.Twilio twilio, String toNumber) {
        if (isBlank(twilio.getAccountSid()) || isBlank(twilio.getAuthToken())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "TWILIO_ACCOUNT_SID and TWILIO_AUTH_TOKEN are required");
        }
        if (!validPhone(twilio.getFromNumber())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "TWILIO_FROM_NUMBER must be an E.164 phone number");
        }
        if (!validPhone(toNumber)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Demo destination must be an E.164 phone number");
        }
        if (isBlank(properties.getPublicBaseUrl()) || !properties.getPublicBaseUrl().startsWith("https://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PUBLIC_BASE_URL must be an https ngrok URL for Twilio");
        }
    }

    private boolean validPhone(String value) {
        return value != null && value.matches(E164_PATTERN);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 5) {
            return "";
        }
        return "***" + phone.substring(phone.length() - 4);
    }
}
