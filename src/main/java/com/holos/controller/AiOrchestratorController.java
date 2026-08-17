package com.holos.controller;

import com.holos.domain.AgentTurn;
import com.holos.domain.ConversationMemory;
import com.holos.service.BankingVoiceAgentService;
import com.holos.service.PromptPolicy;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.UUID;
import com.holos.config.AgentProperties;
import com.holos.domain.CallSession;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.context.TenantAccessDeniedException;
import com.holos.tenant.context.TenantAccessResolver;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stage 7's chat channel: plain text in, plain text out, over synchronous HTTP — no telephony, no
 * WebSocket, no {@code media-runtime}. Every session started here carries channel {@code "CHAT"}
 * (see {@link com.holos.domain.CallSession#isChatChannel()}), which makes
 * {@code BankingVoiceAgentService} skip the realtime/TTS provider on every turn (there is no audio
 * destination to send to) and skip {@code VOICE_INFRA} usage billing (a chat conversation is not
 * voice infrastructure). Everything else — {@link #handleTurn}, {@link #handleSecureOtp}, workflow
 * routing, escalation, QA, post-call analysis — is the exact same orchestration core a phone call
 * runs through; this controller is genuinely a second transport onto it, not a parallel
 * implementation. Pre-existing as a general programmatic session API before Stage 7 named the
 * requirement explicitly; the routes and shape were already this, so nothing new was built to close
 * that checklist item — only the channel semantics.
 */
@RestController
@RequestMapping("/api/v1/ai/sessions")
public class AiOrchestratorController {

    private final BankingVoiceAgentService bankingVoiceAgentService;
    private final TenantOnboardingService tenantOnboardingService;
    private final TenantAccessResolver tenantAccessResolver;
    private final AgentProperties properties;

    public AiOrchestratorController(
            BankingVoiceAgentService bankingVoiceAgentService,
            TenantOnboardingService tenantOnboardingService,
            TenantAccessResolver tenantAccessResolver,
            AgentProperties properties
    ) {
        this.bankingVoiceAgentService = bankingVoiceAgentService;
        this.tenantOnboardingService = tenantOnboardingService;
        this.tenantAccessResolver = tenantAccessResolver;
        this.properties = properties;
    }

    @PostMapping
    public AiSessionResponse startSession(@Valid @RequestBody AiSessionRequest request) {
        String sessionId = request.sessionId() == null || request.sessionId().isBlank()
                ? UUID.randomUUID().toString()
                : request.sessionId();
        String caller = request.callerPhoneNumber() == null || request.callerPhoneNumber().isBlank()
                ? "unknown"
                : request.callerPhoneNumber();
        String tenantId = resolveSessionTenant(request.tenantId());
        return AiSessionResponse.from(bankingVoiceAgentService.startSession(
                sessionId,
                caller,
                request.deviceId(),
                "CHAT",
                tenantId
        ));
    }

    @PostMapping("/{sessionId}/turns")
    public AgentTurn handleTurn(
            @PathVariable String sessionId,
            @Valid @RequestBody AiTurnRequest request
    ) {
        requireSessionAccess(sessionId);
        return bankingVoiceAgentService.handleCustomerUtterance(sessionId, request.text());
    }

    @PostMapping("/{sessionId}/secure-otp")
    public AgentTurn handleSecureOtp(
            @PathVariable String sessionId,
            @Valid @RequestBody SecureOtpRequest request
    ) {
        requireSessionAccess(sessionId);
        return bankingVoiceAgentService.handleSecureOtp(sessionId, request.otpCode());
    }

    @PostMapping("/{sessionId}/voice-biometric-assertions")
    public AgentTurn handleVoiceBiometricAssertion(
            @PathVariable String sessionId,
            @Valid @RequestBody VoiceBiometricAssertionRequest request
    ) {
        requireSessionAccess(sessionId);
        return bankingVoiceAgentService.handleVoiceBiometricAssertion(
                sessionId,
                request.assertionToken()
        );
    }

    @GetMapping("/{sessionId}/memory")
    public ConversationMemory memory(@PathVariable String sessionId) {
        requireSessionAccess(sessionId);
        return bankingVoiceAgentService.findMemory(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("AI session not found: " + sessionId));
    }

    @GetMapping("/{sessionId}/prompt-policy")
    public PromptPolicy promptPolicy(@PathVariable String sessionId) {
        requireSessionAccess(sessionId);
        return bankingVoiceAgentService.promptPolicy(sessionId);
    }

    /**
     * Session ids are caller-supplied and these routes carry no {@code tenantId} path variable, so
     * {@code TenantContextInterceptor} cannot protect them. Without this check a principal entitled
     * to one tenant could drive another tenant's live call, submit an OTP into it, or read its
     * conversation memory, simply by naming its session id.
     *
     * <p>Resolving against the session's own tenant reuses the same entitlement rules as every other
     * tenant-scoped route: a tenant credential must match, and platform-admin may cross tenants.
     */
    private void requireSessionAccess(String sessionId) {
        bankingVoiceAgentService.findSession(sessionId)
                .ifPresent(session -> tenantAccessResolver.resolve(session.getTenantId()));
    }

    /**
     * Sessions must name their tenant. When security is enabled there is no default: an omitted
     * tenant fails closed rather than silently landing production traffic in the shared demo tenant.
     * With security disabled (local demo, tests) the browser demo tenant remains available.
     */
    private String resolveSessionTenant(String requestedTenantId) {
        boolean securityEnabled = properties.getSecurity().isEnabled();
        if (requestedTenantId == null || requestedTenantId.isBlank()) {
            if (securityEnabled) {
                throw new TenantAccessDeniedException("A tenant is required to start a session.");
            }
            return CallSession.DEFAULT_TENANT_ID;
        }

        String tenantId = requestedTenantId.trim().toLowerCase(Locale.ROOT);
        if (securityEnabled) {
            return tenantAccessResolver.resolve(tenantId).tenantId();
        }
        if (!CallSession.DEFAULT_TENANT_ID.equals(tenantId)) {
            tenantOnboardingService.requireActive(tenantId);
        }
        return tenantId;
    }
}
