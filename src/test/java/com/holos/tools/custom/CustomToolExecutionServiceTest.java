package com.holos.tools.custom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.domain.CallSession;
import com.holos.industry.IndustryType;
import com.holos.service.ToolCallResult;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Uses the real {@code CustomToolDefinitionService} and {@code ToolAuthorizationService} beans —
 * the property worth proving is that a registered custom tool actually flows through the real
 * authorization gate, not a re-implementation of it — and a mocked {@link WebhookToolInvoker} so no
 * network call is needed to prove the dispatch and result-mapping logic.
 */
@SpringBootTest
@Transactional
class CustomToolExecutionServiceTest {

    private static final String TENANT = "acme-bank";

    @Autowired
    private CustomToolDefinitionService customToolDefinitionService;

    @Autowired
    private com.holos.tools.ToolAuthorizationService toolAuthorizationService;

    @Test
    void anUnregisteredCustomToolIsNotExecuted() {
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        CustomToolExecutionService service = new CustomToolExecutionService(
                customToolDefinitionService, toolAuthorizationService, invoker, new com.fasterxml.jackson.databind.ObjectMapper());

        ToolCallResult result = service.execute(
                new CallSession("call-1", "+15551234567", TENANT),
                IndustryType.FINANCIAL_SERVICES, "does_not_exist", Map.of());

        assertThat(result.executed()).isFalse();
        assertThat(result.userMessage()).contains("not registered");
    }

    @Test
    void aConsequentialCustomToolRequiresConfirmationBeforeCallingTheWebhook() {
        customToolDefinitionService.register(
                TENANT, "issue_refund", "Issue a refund to the customer.",
                Set.of(IndustryType.FINANCIAL_SERVICES), "https://api.acme-bank.example/refund",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.FINANCIAL,
                ToolIdempotency.IDEMPOTENT_KEYED, true, 5000, 1
        );
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        CustomToolExecutionService service = new CustomToolExecutionService(
                customToolDefinitionService, toolAuthorizationService, invoker, new com.fasterxml.jackson.databind.ObjectMapper());

        ToolCallResult result = service.execute(
                new CallSession("call-1", "+15551234567", TENANT),
                IndustryType.FINANCIAL_SERVICES, "issue_refund", Map.of());

        assertThat(result.isConfirmationRequired()).isTrue();
        assertThat(result.executed()).isFalse();
    }

    @Test
    void aSuccessfulWebhookCallProducesAnExecutedSuccessfulResult() {
        customToolDefinitionService.register(
                TENANT, "check_loyalty_points", "Look up loyalty points.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        when(invoker.invoke(anyString(), anyString(), any(Duration.class)))
                .thenReturn(new WebhookToolResult(200, "{\"points\":120}"));
        CustomToolExecutionService service = new CustomToolExecutionService(
                customToolDefinitionService, toolAuthorizationService, invoker, new com.fasterxml.jackson.databind.ObjectMapper());

        ToolCallResult result = service.execute(
                new CallSession("call-1", "+15551234567", TENANT),
                IndustryType.FINANCIAL_SERVICES, "check_loyalty_points", Map.of("customerId", "cust-1"));

        assertThat(result.executed()).isTrue();
        assertThat(result.success()).isTrue();
        assertThat(result.safePayload()).containsEntry("responseBody", "{\"points\":120}");
    }

    @Test
    void aWebhookInvocationFailureProducesAnExecutedUnsuccessfulResultRatherThanThrowing() {
        customToolDefinitionService.register(
                TENANT, "check_loyalty_points", "Look up loyalty points.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        when(invoker.invoke(anyString(), anyString(), any(Duration.class)))
                .thenThrow(new WebhookInvocationException("Failed to call the endpoint."));
        CustomToolExecutionService service = new CustomToolExecutionService(
                customToolDefinitionService, toolAuthorizationService, invoker, new com.fasterxml.jackson.databind.ObjectMapper());

        ToolCallResult result = service.execute(
                new CallSession("call-1", "+15551234567", TENANT),
                IndustryType.FINANCIAL_SERVICES, "check_loyalty_points", Map.of());

        assertThat(result.executed()).isTrue();
        assertThat(result.success()).isFalse();
    }

    @Test
    void anIdempotentWebhookRetriesWithinItsBoundAndReportsAttemptCount() {
        customToolDefinitionService.register(
                TENANT, "lookup_order", "Look up an order.",
                Set.of(), "https://api.acme-bank.example/order",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.IDEMPOTENT_KEYED, false, 5000, 3
        );
        WebhookToolInvoker invoker = mock(WebhookToolInvoker.class);
        when(invoker.invoke(anyString(), anyString(), any(Duration.class)))
                .thenThrow(new WebhookInvocationException("temporary upstream failure"))
                .thenReturn(new WebhookToolResult(200, "{\"state\":\"ready\"}"));
        CustomToolExecutionService service = new CustomToolExecutionService(
                customToolDefinitionService, toolAuthorizationService, invoker, new com.fasterxml.jackson.databind.ObjectMapper());

        ToolCallResult result = service.execute(
                new CallSession("call-1", "+15551234567", TENANT),
                IndustryType.FINANCIAL_SERVICES, "lookup_order", Map.of("orderId", "ord-1"));

        assertThat(result.success()).isTrue();
        assertThat(result.safePayload()).containsEntry("attempts", 2);
        assertThat(result.safePayload()).containsEntry("maxAttempts", 3);
        verify(invoker, times(2)).invoke(anyString(), anyString(), any(Duration.class));
    }
}
