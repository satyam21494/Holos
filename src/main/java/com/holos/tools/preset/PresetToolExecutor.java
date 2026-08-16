package com.holos.tools.preset;

import com.holos.domain.CallSession;
import com.holos.handoff.HandoffChannel;
import com.holos.handoff.HandoffResult;
import com.holos.handoff.HumanHandoffService;
import com.holos.industry.IndustryType;
import com.holos.provider.dtmf.DtmfInjectionPort;
import com.holos.provider.dtmf.DtmfInjectionRequest;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.service.ToolCallResult;
import com.holos.tools.ToolAuthorizationDecision;
import com.holos.tools.ToolAuthorizationService;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Executes the four preset, industry-agnostic call-control tools registered in
 * {@code ToolRegistry}: {@code send_sms}, {@code warm_transfer}, {@code end_call}, and
 * {@code send_dtmf}. Every call passes through the same unmodified
 * {@link ToolAuthorizationService} gate {@code WorkflowToolRouter} and
 * {@code CustomToolExecutionService} already pass through — this class adds no new authorization
 * logic of its own, only the four tools' real effects.
 *
 * <p>Deliberately not yet wired into the live realtime handler: the current live dispatch path
 * ({@code WorkflowToolRouter}) is a fixed switch over the {@code CallIntent} enum, not an arbitrary
 * model-proposed tool name, so there is nowhere for a preset tool call to arrive from during a real
 * call yet. That generalization — letting the model propose any registered or custom tool name, not
 * just one mapped from a classified intent — is separate work, the same honest scope boundary drawn
 * for the custom webhook tool type in this same slice.
 */
@Service
public class PresetToolExecutor {

    private final ToolAuthorizationService toolAuthorizationService;
    private final SmsProviderPort smsProviderPort;
    private final HumanHandoffService humanHandoffService;
    private final DtmfInjectionPort dtmfInjectionPort;

    public PresetToolExecutor(
            ToolAuthorizationService toolAuthorizationService,
            SmsProviderPort smsProviderPort,
            HumanHandoffService humanHandoffService,
            DtmfInjectionPort dtmfInjectionPort
    ) {
        this.toolAuthorizationService = toolAuthorizationService;
        this.smsProviderPort = smsProviderPort;
        this.humanHandoffService = humanHandoffService;
        this.dtmfInjectionPort = dtmfInjectionPort;
    }

    public ToolCallResult sendSms(CallSession session, IndustryType industry, String toPhoneNumber, String body) {
        ToolCallResult gate = authorize("send_sms", session, industry, "Just to confirm: should I text you now?");
        if (gate != null) {
            return gate;
        }
        smsProviderPort.send(new SmsMessage(session.getTenantId(), toPhoneNumber, body));
        return new ToolCallResult(
                "send_sms", true, true, null, "I've sent that by text.", Map.of("toPhoneNumber", toPhoneNumber));
    }

    public ToolCallResult warmTransfer(
            CallSession session, IndustryType industry, HandoffChannel channel, String destination
    ) {
        ToolCallResult gate = authorize(
                "warm_transfer", session, industry, "Just to confirm: should I transfer you to a colleague?");
        if (gate != null) {
            return gate;
        }
        HandoffResult result = humanHandoffService.handOff(session, channel, destination);
        return new ToolCallResult(
                "warm_transfer",
                true,
                result.accepted(),
                result.providerReference(),
                result.message(),
                Map.of("channel", channel.name())
        );
    }

    public ToolCallResult endCall(CallSession session, IndustryType industry) {
        ToolCallResult gate = authorize("end_call", session, industry, "Just to confirm: should I end the call now?");
        if (gate != null) {
            return gate;
        }
        session.requestEndCall();
        return new ToolCallResult("end_call", true, true, null, "Ending the call now.", Map.of());
    }

    public ToolCallResult sendDtmf(CallSession session, IndustryType industry, String digits) {
        ToolCallResult gate = authorize("send_dtmf", session, industry, null);
        if (gate != null) {
            return gate;
        }
        dtmfInjectionPort.inject(new DtmfInjectionRequest(session.getTenantId(), session.getSessionId(), digits));
        return new ToolCallResult("send_dtmf", true, true, null, "Sent.", Map.of("digits", digits));
    }

    /**
     * Returns a terminal {@link ToolCallResult} if the caller must not proceed (denied, or waiting
     * on confirmation), or {@code null} if the caller is clear to perform the tool's real effect.
     */
    private ToolCallResult authorize(
            String toolName, CallSession session, IndustryType industry, String confirmationPrompt
    ) {
        ToolAuthorizationDecision decision = toolAuthorizationService.authorize(
                toolName, session, industry, session.isPendingActionConfirmed());
        if (!decision.allowed()) {
            return ToolCallResult.notExecuted(decision.denialReason());
        }
        if (decision.confirmationRequired()) {
            return ToolCallResult.confirmationRequired(toolName, confirmationPrompt);
        }
        return null;
    }
}
