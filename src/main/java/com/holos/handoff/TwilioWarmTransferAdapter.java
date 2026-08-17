package com.holos.handoff;

import com.holos.config.AgentProperties;
import com.holos.voice.TwilioCallUpdateCommand;
import com.holos.voice.TwilioOutboundCallClient;
import com.holos.voice.TwilioOutboundCallCommand;
import com.holos.voice.TwilioOutboundCallResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The "speak, then bridge audio with state attached" shape the Stage 6 checklist asks for, built
 * against the only call transport that actually carries a live conversation today: Twilio. (A
 * LiveKit-native call can already be recognised — see {@code LiveKitWebhookController} — but has no
 * conversation flowing through it yet for there to be anything to bridge.)
 *
 * <p>Twilio's own warm-transfer shape, not invented here: redirect the customer's already-connected
 * call into a named conference via Twilio's "Update a Call" API
 * ({@link TwilioOutboundCallClient#updateCall}), then place a second outbound call to the human
 * agent's number into the *same* conference. Twilio bridges every participant's audio automatically
 * once both legs are in it — no media handling of our own is needed, unlike the LiveKit path.
 *
 * <p>The conference name is derived from the session id, which for every Twilio-originated call
 * already <em>is</em> the Twilio {@code CallSid} — see {@code VoiceCallController}'s inbound
 * webhooks, which pass the provider's own {@code CallSid} straight through as
 * {@code startSession}'s session id. No new correlation mechanism was needed.
 */
@Component
@ConditionalOnProperty(name = "agent.handoff.provider", havingValue = "twilio-warm-transfer")
public class TwilioWarmTransferAdapter implements HumanHandoffPort {

    private static final Logger log = LoggerFactory.getLogger(TwilioWarmTransferAdapter.class);
    private static final String CONFERENCE_PREFIX = "conf-";

    private final TwilioOutboundCallClient client;
    private final AgentProperties properties;

    public TwilioWarmTransferAdapter(TwilioOutboundCallClient client, AgentProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public HandoffResult transfer(HandoffRequest request) {
        if (request.channel() != HandoffChannel.PSTN) {
            return HandoffResult.rejected(
                    "Twilio warm transfer only supports PSTN destinations, not " + request.channel());
        }
        if (request.destination() == null || request.destination().isBlank()) {
            return HandoffResult.rejected("No destination phone number was provided for the transfer.");
        }

        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        String sessionId = request.summary().sessionId();
        String conferenceName = CONFERENCE_PREFIX + sessionId;
        String conferenceTwimlUrl = properties.getPublicBaseUrl() + twilio.getConferencePath() + "/" + conferenceName;

        try {
            client.updateCall(new TwilioCallUpdateCommand(
                    twilio.getAccountSid(), twilio.getAuthToken(), sessionId, conferenceTwimlUrl));
        } catch (RuntimeException exception) {
            log.warn("Failed to redirect customer call {} into conference {}: {}",
                    sessionId, conferenceName, exception.getMessage());
            return HandoffResult.rejected("Could not bridge the caller into the transfer.");
        }

        TwilioOutboundCallResult outbound;
        try {
            outbound = client.createCall(new TwilioOutboundCallCommand(
                    twilio.getAccountSid(),
                    twilio.getAuthToken(),
                    twilio.getFromNumber(),
                    request.destination(),
                    conferenceTwimlUrl,
                    properties.getPublicBaseUrl() + twilio.getStatusCallbackPath()
            ));
        } catch (RuntimeException exception) {
            // The customer is already redirected into the (now empty) conference at this point —
            // a real, named limitation of this first slice, not silently ignored: there is no
            // automatic fallback to redirect them back out yet. They hear conference hold audio
            // until an operator intervenes or the call times out.
            log.warn("Customer {} was moved into conference {} but dialing the agent at {} failed: {}",
                    sessionId, conferenceName, request.destination(), exception.getMessage());
            return HandoffResult.rejected(
                    "The caller was placed on hold for transfer, but the specialist could not be reached.");
        }

        log.info("Warm transfer bridging session={} into conference={} with agent call={}",
                sessionId, conferenceName, outbound.callSid());
        return HandoffResult.accepted(outbound.callSid(), "Connecting you with a specialist now.");
    }

    @Override
    public String providerName() {
        return "twilio-warm-transfer";
    }
}
