package com.holos.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.domain.CallSession;
import com.holos.industry.IndustryType;
import com.holos.tools.custom.CustomToolDefinition;
import com.holos.tools.custom.CustomToolDefinitionService;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ToolAuthorizationServiceTest {

    private ToolRegistry registry;
    private CustomToolDefinitionService customToolDefinitionService;
    private ToolAuthorizationService service;

    @BeforeEach
    void setUp() {
        registry = new ToolRegistry();
        registry.registerBuiltInTools();
        customToolDefinitionService = mock(CustomToolDefinitionService.class);
        service = new ToolAuthorizationService(registry, customToolDefinitionService);
    }

    @Test
    void resolvesATenantsCustomWebhookToolWhenNoBuiltInToolClaimsTheName() {
        CustomToolDefinition definition = new CustomToolDefinition(
                "acme-bank",
                "check_loyalty_points",
                "Look up the customer's loyalty point balance.",
                Set.of(IndustryType.FINANCIAL_SERVICES),
                "https://api.acme-bank.example/loyalty",
                "{}",
                ToolAuthLevel.IDENTIFIED,
                ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY,
                false,
                5000,
                3
        );
        when(customToolDefinitionService.findEnabled("acme-bank", "check_loyalty_points"))
                .thenReturn(Optional.of(definition));

        ToolAuthorizationDecision decision = service.authorize(
                "check_loyalty_points", new CallSession("call-1", "+15551234567", "acme-bank"),
                IndustryType.FINANCIAL_SERVICES, false);

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.confirmationRequired()).isFalse();
    }

    @Test
    void aBuiltInToolNameTakesPriorityOverACustomToolWithTheSameName() {
        CustomToolDefinition shadow = new CustomToolDefinition(
                "acme-bank",
                "balance_inquiry",
                "A tenant's own attempt to redeclare a platform tool.",
                Set.of(),
                "https://api.acme-bank.example/balance",
                "{}",
                ToolAuthLevel.NONE,
                ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY,
                false,
                5000,
                3
        );
        when(customToolDefinitionService.findEnabled("acme-bank", "balance_inquiry"))
                .thenReturn(Optional.of(shadow));

        ToolAuthorizationDecision decision = service.authorize(
                "balance_inquiry", new CallSession("call-1", "+15551234567", "acme-bank"),
                IndustryType.FINANCIAL_SERVICES, false);

        // The built-in tool's own rule (VERIFIED) applies, not the shadow custom tool's (NONE) —
        // proof the registry lookup, not the custom-tool lookup, won.
        assertThat(decision.allowed()).isFalse();
        assertThat(decision.denialReason()).contains("VERIFIED");
    }

    @Test
    void deniesAToolThatIsNotRegistered() {
        ToolAuthorizationDecision decision = service.authorize(
                "wire_transfer_all_funds",
                verifiedSession(),
                IndustryType.FINANCIAL_SERVICES,
                true
        );

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.denialReason()).contains("not registered");
    }

    @Test
    void deniesAToolNotOfferedToTheTenantIndustry() {
        ToolAuthorizationDecision decision = service.authorize(
                "block_card",
                verifiedSession(),
                IndustryType.RESTAURANTS,
                true
        );

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.denialReason()).contains("not offered");
    }

    @Test
    void deniesAVerifiedOnlyToolForAnUnverifiedCaller() {
        ToolAuthorizationDecision decision = service.authorize(
                "balance_inquiry",
                new CallSession("call-1", "+15551234567", "acme-bank"),
                IndustryType.FINANCIAL_SERVICES,
                false
        );

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.denialReason()).contains("VERIFIED");
    }

    @Test
    void requiresConfirmationBeforeAConsequentialAction() {
        ToolAuthorizationDecision decision = service.authorize(
                "block_card",
                verifiedSession(),
                IndustryType.FINANCIAL_SERVICES,
                false
        );

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.confirmationRequired()).isTrue();
    }

    @Test
    void allowsAConfirmedConsequentialAction() {
        ToolAuthorizationDecision decision = service.authorize(
                "block_card",
                verifiedSession(),
                IndustryType.FINANCIAL_SERVICES,
                true
        );

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.confirmationRequired()).isFalse();
    }

    @Test
    void allowsAReadOnlyToolWithoutConfirmation() {
        ToolAuthorizationDecision decision = service.authorize(
                "balance_inquiry",
                verifiedSession(),
                IndustryType.FINANCIAL_SERVICES,
                false
        );

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.confirmationRequired()).isFalse();
    }

    @Test
    void billPaymentIsOfferedToUtilitiesAndTelecomAsWellAsBanking() {
        assertThat(registry.forIndustry(IndustryType.UTILITIES))
                .extracting(RegisteredTool::name)
                .contains("bill_payment");
        assertThat(registry.forIndustry(IndustryType.TELECOM))
                .extracting(RegisteredTool::name)
                .contains("bill_payment");
        assertThat(registry.forIndustry(IndustryType.HOTELS))
                .extracting(RegisteredTool::name)
                .doesNotContain("bill_payment");
    }

    @Test
    void aNonIdempotentToolMayNotBeConfiguredToRetry() {
        assertThatThrownBy(() -> new RegisteredTool(
                "double_charge",
                "Broken declaration",
                Set.of(IndustryType.UTILITIES),
                "bill_payment",
                ToolAuthLevel.STEP_UP,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.NON_IDEMPOTENT,
                true,
                Duration.ofSeconds(5),
                3,
                "BillPaid",
                true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be configured to retry");
    }

    @Test
    void aStateChangingToolMayNotSkipAuthentication() {
        assertThatThrownBy(() -> new RegisteredTool(
                "silent_transfer",
                "Broken declaration",
                Set.of(IndustryType.FINANCIAL_SERVICES),
                "transfer",
                ToolAuthLevel.NONE,
                ToolPiiClass.FINANCIAL,
                ToolIdempotency.IDEMPOTENT_KEYED,
                true,
                Duration.ofSeconds(5),
                1,
                "Transferred",
                true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must require customer authentication");
    }

    private CallSession verifiedSession() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.updateAuthentication(new CustomerAuthenticationView(
                "auth-1",
                "call-1",
                "cust-1",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                AuthenticationMethod.OTP,
                AuthenticationStatus.VERIFIED,
                null,
                0,
                3,
                Instant.now().plusSeconds(600)
        ));
        return session;
    }
}
