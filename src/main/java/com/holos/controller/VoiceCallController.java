package com.holos.controller;

import com.holos.campaign.CampaignConversionResolver;
import com.holos.config.AgentProperties;
import com.holos.domain.CallSession;
import com.holos.observability.OperationalMetrics;
import com.holos.service.BankingVoiceAgentService;
import com.holos.telephony.InboundCallRoutingService;
import com.holos.telephony.stream.RecordStreamLifecycleCallbackRequest;
import com.holos.telephony.stream.StreamLifecycleStatus;
import com.holos.telephony.stream.TelephonyStreamLifecycle;
import com.holos.telephony.stream.TelephonyStreamLifecycleService;
import com.holos.voice.DemoCallRequest;
import com.holos.voice.DemoCallResponse;
import com.holos.voice.TelephonySignatureValidator;
import com.holos.voice.TwilioDemoCallService;
import com.holos.voice.VoiceProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

@RestController
public class VoiceCallController {

    private final AgentProperties properties;
    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final TelephonySignatureValidator signatureValidator;
    private final TwilioDemoCallService twilioDemoCallService;
    private final OperationalMetrics operationalMetrics;
    private final CampaignConversionResolver campaignConversionResolver;
    private final InboundCallRoutingService inboundCallRoutingService;
    private final TelephonyStreamLifecycleService streamLifecycleService;

    public VoiceCallController(
            AgentProperties properties,
            BankingVoiceAgentService bankingVoiceAgentService,
            TelephonySignatureValidator signatureValidator,
            TwilioDemoCallService twilioDemoCallService,
            OperationalMetrics operationalMetrics,
            CampaignConversionResolver campaignConversionResolver,
            InboundCallRoutingService inboundCallRoutingService,
            TelephonyStreamLifecycleService streamLifecycleService
    ) {
        this.properties = properties;
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.signatureValidator = signatureValidator;
        this.twilioDemoCallService = twilioDemoCallService;
        this.operationalMetrics = operationalMetrics;
        this.campaignConversionResolver = campaignConversionResolver;
        this.inboundCallRoutingService = inboundCallRoutingService;
        this.streamLifecycleService = streamLifecycleService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "bank-voice-agent");
    }

    @GetMapping("/voice/demo")
    public void voiceDemo(HttpServletResponse response) throws IOException {
        response.sendRedirect("/voice-demo.html");
    }

    @PostMapping(value = "/api/v1/voice/twilio/demo-call", consumes = MediaType.APPLICATION_JSON_VALUE)
    public DemoCallResponse startTwilioDemoCall(@RequestBody(required = false) DemoCallRequest request) {
        return twilioDemoCallService.startDemoCall(request);
    }

    @PostMapping(
            value = "/voice/inbound",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public String inboundCall(@RequestParam MultiValueMap<String, String> form) {
        String callSid = firstOrDefault(form, "CallSid", UUID.randomUUID().toString());
        String from = firstOrDefault(form, "From", "unknown");
        String to = firstOrDefault(form, "To", "");
        CallSession session = startRoutedSession(callSid, from, to, VoiceProvider.TWILIO);
        return twimlFor(session, VoiceProvider.TWILIO);
    }

    @PostMapping(
            value = "/voice/twilio/inbound",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public String twilioInboundCall(
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(name = "X-Twilio-Signature", required = false) String signature,
            HttpServletRequest request
    ) {
        validateTwilioIfConfigured(form, signature, request);
        String callSid = firstOrDefault(form, "CallSid", UUID.randomUUID().toString());
        String from = firstOrDefault(form, "From", "unknown");
        String to = firstOrDefault(form, "To", "");
        CallSession session = startRoutedSession(callSid, from, to, VoiceProvider.TWILIO);
        return twimlFor(session, VoiceProvider.TWILIO);
    }

    @PostMapping(
            value = "/voice/twilio/status",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE
    )
    public Map<String, Object> twilioStatus(
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(name = "X-Twilio-Signature", required = false) String signature,
            HttpServletRequest request
    ) {
        validateTwilioIfConfigured(form, signature, request);
        String callSid = firstOrDefault(form, "CallSid", "");
        String callStatus = firstOrDefault(form, "CallStatus", "");
        campaignConversionResolver.resolve(callSid, callStatus, form.getFirst("CallDuration"));
        return Map.of(
                "status", "accepted",
                "provider", VoiceProvider.TWILIO.name(),
                "callSid", callSid,
                "callStatus", callStatus
        );
    }

    @PostMapping(
            value = "/voice/exotel/inbound",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public String exotelInboundCall(
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(name = "X-Exotel-Token", required = false) String token
    ) {
        validateExotelIfConfigured(token);
        String callSid = firstOrDefault(form, "CallSid", firstOrDefault(form, "CallUUID", UUID.randomUUID().toString()));
        String from = firstOrDefault(form, "From", firstOrDefault(form, "FromNumber", "unknown"));
        String to = firstOrDefault(form, "To", firstOrDefault(form, "ToNumber", ""));
        CallSession session = startRoutedSession(callSid, from, to, VoiceProvider.EXOTEL);
        return twimlFor(session, VoiceProvider.EXOTEL);
    }

    @PostMapping(
            value = "/voice/exotel/status",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE
    )
    public Map<String, Object> exotelStatus(
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(name = "X-Exotel-Token", required = false) String token
    ) {
        validateExotelIfConfigured(token);
        return Map.of(
                "status", "accepted",
                "provider", VoiceProvider.EXOTEL.name(),
                "callSid", firstOrDefault(form, "CallSid", firstOrDefault(form, "CallUUID", "")),
                "callStatus", firstOrDefault(form, "CallStatus", firstOrDefault(form, "Status", ""))
        );
    }

    /**
     * Optional provider adapter callback. WebSocket start/stop/error messages are the primary
     * source of truth; this endpoint lets a provider integration reconcile a callback received
     * outside the socket without accepting a tenant id from the provider.
     */
    @PostMapping(
            value = "/voice/{provider}/stream/status",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE
    )
    public Map<String, Object> streamStatus(
            @PathVariable String provider,
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(name = "X-Twilio-Signature", required = false) String twilioSignature,
            @RequestHeader(name = "X-Exotel-Token", required = false) String exotelToken,
            HttpServletRequest request
    ) {
        VoiceProvider voiceProvider = parseStreamProvider(provider);
        if (voiceProvider == VoiceProvider.TWILIO) {
            validateTwilioIfConfigured(form, twilioSignature, request);
        } else {
            validateExotelIfConfigured(exotelToken);
        }
        String sessionId = firstOrDefault(form, "SessionId",
                firstOrDefault(form, "CallSid", firstOrDefault(form, "CallUUID", "")));
        String streamId = firstOrDefault(form, "StreamId",
                firstOrDefault(form, "StreamSid", firstOrDefault(form, "StreamUUID", "")));
        StreamLifecycleStatus lifecycleStatus = parseStreamStatus(firstOrDefault(
                form, "StreamStatus", firstOrDefault(form, "Event", firstOrDefault(form, "Status", ""))));
        Long durationMillis = durationMillis(firstOrDefault(form, "StreamDuration",
                firstOrDefault(form, "Duration", "")));
        String reason = firstOrDefault(form, "Reason", firstOrDefault(form, "Error", ""));
        String providerEventId = firstOrDefault(form, "EventId",
                firstOrDefault(form, "EventSid", ""));
        TelephonyStreamLifecycle lifecycle = streamLifecycleService.providerCallback(
                new RecordStreamLifecycleCallbackRequest(
                        voiceProvider,
                        lifecycleStatus,
                        sessionId,
                        streamId,
                        durationMillis,
                        reason,
                        Instant.now(),
                        providerEventId
                )
        );
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "accepted");
        response.put("provider", voiceProvider.name());
        response.put("sessionId", lifecycle.getSessionId());
        response.put("streamId", lifecycle.getStreamId());
        response.put("streamStatus", lifecycle.getStatus().name());
        response.put("durationMillis", lifecycle.getDurationMillis());
        response.put("reason", lifecycle.getReason());
        return response;
    }

    @PostMapping(value = "/openai/realtime/incoming", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> openAiSipIncoming(
            @RequestBody Map<String, Object> event,
            @RequestHeader(name = "OpenAI-Webhook-Secret", required = false) String webhookSecret
    ) {
        validateOpenAiIfConfigured(webhookSecret);
        String sessionId = String.valueOf(event.getOrDefault("id", UUID.randomUUID().toString()));
        bankingVoiceAgentService.startSession(
                sessionId,
                "sip-caller",
                "",
                VoiceProvider.OPENAI_REALTIME.name()
        );
        return Map.of(
                "status", "accepted",
                "provider", VoiceProvider.OPENAI_REALTIME.name(),
                "sessionId", sessionId,
                "next", "Webhook accepted. Attach OpenAI Realtime session accept/update and audio events here."
        );
    }

    /**
     * TwiML both legs of a warm transfer join: the customer's live call, redirected here via
     * Twilio's "Update a Call" API ({@code TwilioOutboundCallClient.updateCall}), and a fresh
     * outbound call to the human agent ({@code TwilioWarmTransferAdapter}). Twilio bridges audio
     * between every participant in the same named conference automatically — this endpoint does
     * not need to know which call is which, only the conference name both legs were given.
     */
    @PostMapping(
            value = "/voice/twilio/conference/{conferenceName}",
            produces = MediaType.APPLICATION_XML_VALUE
    )
    public String conferenceTwiml(@PathVariable String conferenceName) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <Response>
                    <Dial>
                        <Conference>%s</Conference>
                    </Dial>
                </Response>
                """.formatted(xml(conferenceName));
    }

    /** Resolves the dialed number to a tenant/agent via {@link InboundCallRoutingService} and
     * starts the session against that resolution; an unresolved number (never provisioned through
     * this platform) falls back to the platform-default tenant and prompt exactly as this
     * controller behaved before number-based routing existed. */
    private CallSession startRoutedSession(String callSid, String from, String to, VoiceProvider provider) {
        InboundCallRoutingService.InboundRoute route = inboundCallRoutingService.resolve(to).orElse(null);
        if (route == null) {
            return bankingVoiceAgentService.startSession(callSid, from, "", provider.name());
        }
        return bankingVoiceAgentService.startSession(callSid, from, "", provider.name(), route.tenantId(), route.agentId());
    }

    /** {@code tenantId}/{@code agentId} MUST be carried as {@code <Stream><Parameter>} values, not
     * left to be re-resolved once the media WebSocket connects: {@code BankMediaStreamHandler}'s own
     * {@code startSession} call on the Twilio/Exotel "start" event creates a second, distinct
     * {@link CallSession} for the same call id and overwrites this one -- without these parameters
     * that second call silently falls back to the platform default, discarding whatever this
     * webhook resolved. See {@code InboundCallRoutingService}. */
    /** Does NOT mark {@code session.markConsentDisclosed()} here despite this being where the
     * {@code <Say>} disclosure text is generated: this {@code session} object is the one created by
     * the HTTP webhook's own {@code startSession} call, which {@code BankMediaStreamHandler}'s
     * "start" event handler discards and replaces with a second, distinct {@link CallSession} the
     * moment the media stream actually connects (see that class's own comment on why) -- a flag set
     * here would be silently lost exactly like {@code tenantId}/{@code agentId} were before this
     * fix, and was live-verified doing exactly that before this comment was written. Consent is
     * marked in {@code BankMediaStreamHandler.startSessionIfNeeded} instead, on the session object
     * that actually survives. */
    private String twimlFor(CallSession session, VoiceProvider provider) {
        String streamUrl = mediaStreamUrl(session, provider);
        StringBuilder response = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <Response>
                    <Say voice="alice">Welcome to %s. This call may be handled by an automated assistant and may be recorded for security, quality, and compliance. By continuing, you consent to automated assistance and call recording where permitted by law.</Say>
                    <Connect>
                        <Stream url="%s">
                            <Parameter name="sessionId" value="%s"/>
                            <Parameter name="caller" value="%s"/>
                            <Parameter name="provider" value="%s"/>
                            <Parameter name="tenantId" value="%s"/>
                            <Parameter name="channel" value="%s"/>
                """.formatted(
                xml(properties.getBankName()),
                xml(streamUrl),
                xml(session.getSessionId()),
                xml(session.getCallerPhoneNumber()),
                provider.name(),
                xml(session.getTenantId()),
                xml(session.getChannel())
        ));
        if (session.getCustomerId() != null && !session.getCustomerId().isBlank()) {
            response.append("            <Parameter name=\"userId\" value=\"")
                    .append(xml(session.getCustomerId()))
                    .append("\"/>\n");
        }
        if (session.getAgentId() != null && !session.getAgentId().isBlank()) {
            response.append("            <Parameter name=\"agentId\" value=\"")
                    .append(xml(session.getAgentId()))
                    .append("\"/>\n");
        }
        response.append("""
                        </Stream>
                    </Connect>
                </Response>
                """);
        return response.toString();
    }

    private String mediaStreamUrl(CallSession session, VoiceProvider provider) {
        String base = properties.getPublicBaseUrl();
        String wsBase = base.startsWith("https://")
                ? "wss://" + base.substring("https://".length())
                : "ws://" + base.replaceFirst("^http://", "");
        return wsBase + "/media-stream";
    }

    private void validateTwilioIfConfigured(
            MultiValueMap<String, String> form,
            String signature,
            HttpServletRequest request
    ) {
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        if (!twilio.isValidateSignature()) {
            return;
        }
        boolean valid = signatureValidator.isValidTwilioSignature(
                properties.getPublicBaseUrl(),
                request.getRequestURI(),
                form,
                signature,
                twilio.getAuthToken()
        );
        if (!valid) {
            operationalMetrics.recordWebhookSignatureFailure(VoiceProvider.TWILIO.name());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid Twilio signature");
        }
    }

    private void validateExotelIfConfigured(String token) {
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        if (!exotel.isValidateSignature()) {
            return;
        }
        if (!signatureValidator.isValidSharedSecret(exotel.getToken(), token)) {
            operationalMetrics.recordWebhookSignatureFailure(VoiceProvider.EXOTEL.name());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid Exotel token");
        }
    }

    private void validateOpenAiIfConfigured(String webhookSecret) {
        AgentProperties.OpenAi openai = properties.getVoice().getOpenai();
        if (!openai.isValidateWebhook()) {
            return;
        }
        if (!signatureValidator.isValidSharedSecret(openai.getWebhookSecret(), webhookSecret)) {
            operationalMetrics.recordWebhookSignatureFailure(VoiceProvider.OPENAI_REALTIME.name());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid OpenAI webhook secret");
        }
    }

    private VoiceProvider parseStreamProvider(String value) {
        try {
            VoiceProvider provider = VoiceProvider.valueOf(value.trim().toUpperCase());
            if (provider != VoiceProvider.TWILIO && provider != VoiceProvider.EXOTEL) {
                throw new IllegalArgumentException("Only Twilio and Exotel stream callbacks are supported.");
            }
            return provider;
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported stream callback provider", exception);
        }
    }

    private StreamLifecycleStatus parseStreamStatus(String value) {
        return switch (value == null ? "" : value.trim().toLowerCase()) {
            case "start", "started", "stream-started", "connected" -> StreamLifecycleStatus.STARTED;
            case "stop", "stopped", "stream-stopped", "completed", "closed" -> StreamLifecycleStatus.STOPPED;
            case "fail", "failed", "error", "stream-failed" -> StreamLifecycleStatus.FAILED;
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Stream callback status must be started, stopped, or failed.");
        };
    }

    private Long durationMillis(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Math.multiplyExact(Long.parseLong(value.trim()), 1_000L);
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stream duration must be whole seconds.", exception);
        }
    }

    private String firstOrDefault(MultiValueMap<String, String> form, String key, String fallback) {
        String value = form.getFirst(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private String xml(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }
}
