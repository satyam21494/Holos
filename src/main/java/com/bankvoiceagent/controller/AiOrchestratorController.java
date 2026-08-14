package com.bankvoiceagent.controller;

import com.bankvoiceagent.domain.AgentTurn;
import com.bankvoiceagent.domain.ConversationMemory;
import com.bankvoiceagent.service.BankingVoiceAgentService;
import com.bankvoiceagent.service.PromptPolicy;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.UUID;
import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.tenant.TenantOnboardingService;
import com.bankvoiceagent.tenant.context.TenantAccessDeniedException;
import com.bankvoiceagent.tenant.context.TenantAccessResolver;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
                "BROWSER_API",
                tenantId
        ));
    }

    @PostMapping("/{sessionId}/turns")
    public AgentTurn handleTurn(
            @PathVariable String sessionId,
            @Valid @RequestBody AiTurnRequest request
    ) {
        return bankingVoiceAgentService.handleCustomerUtterance(sessionId, request.text());
    }

    @PostMapping("/{sessionId}/secure-otp")
    public AgentTurn handleSecureOtp(
            @PathVariable String sessionId,
            @Valid @RequestBody SecureOtpRequest request
    ) {
        return bankingVoiceAgentService.handleSecureOtp(sessionId, request.otpCode());
    }

    @PostMapping("/{sessionId}/voice-biometric-assertions")
    public AgentTurn handleVoiceBiometricAssertion(
            @PathVariable String sessionId,
            @Valid @RequestBody VoiceBiometricAssertionRequest request
    ) {
        return bankingVoiceAgentService.handleVoiceBiometricAssertion(
                sessionId,
                request.assertionToken()
        );
    }

    @GetMapping("/{sessionId}/memory")
    public ConversationMemory memory(@PathVariable String sessionId) {
        return bankingVoiceAgentService.findMemory(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("AI session not found: " + sessionId));
    }

    @GetMapping("/{sessionId}/prompt-policy")
    public PromptPolicy promptPolicy(@PathVariable String sessionId) {
        return bankingVoiceAgentService.promptPolicy(sessionId);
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
