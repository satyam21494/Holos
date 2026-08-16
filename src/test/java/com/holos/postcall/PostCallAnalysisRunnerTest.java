package com.holos.postcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.postcall.extraction.ExtractionResult;
import com.holos.postcall.extraction.PostCallExtractionGateway;
import com.holos.sessions.CallTranscriptEntry;
import com.holos.sessions.CallTranscriptEntryRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Uses the real {@code PostCallAnalysisSchemaService} and repositories — the property worth proving
 * is that a registered schema actually gets loaded and its result actually gets stored, not a
 * re-implementation of either — with only {@link PostCallExtractionGateway} mocked, the same
 * "mock the already-thoroughly-tested collaborator" layering {@code CustomToolExecutionServiceTest}
 * already established for its own consumer.
 */
@SpringBootTest
@Transactional
class PostCallAnalysisRunnerTest {

    private static final String TENANT = "acme-bank";

    @Autowired
    private PostCallAnalysisSchemaService schemaService;

    @Autowired
    private CallTranscriptEntryRepository transcriptEntryRepository;

    @Autowired
    private PostCallAnalysisResultRepository resultRepository;

    @Autowired
    private PostCallAnalysisDeliveryRepository deliveryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void aTenantWithNoRegisteredSchemaNeverTouchesTheGatewayOrTranscript() {
        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        PostCallAnalysisRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verifyNoInteractions(gateway);
        assertThat(resultRepository.findBySessionId("call-1")).isEmpty();
    }

    @Test
    void aRegisteredSchemaIsEvaluatedAgainstTheOrderedTranscriptAndTheResultIsStored() {
        schemaService.register(TENANT, "standard-qa", null, List.of(
                new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of())
        ));
        saveTranscriptEntry("call-1", 2, "agent", "Sure, I can refund that.");
        saveTranscriptEntry("call-1", 1, "customer", "I want a refund.");

        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        when(gateway.evaluate(anyList(), anyString()))
                .thenReturn(new ExtractionResult(Map.of("offered_refund", "true")));
        PostCallAnalysisRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verify(gateway).evaluate(anyList(), eq("customer: I want a refund.\nagent: Sure, I can refund that."));
        List<PostCallAnalysisResult> stored = resultRepository.findBySessionId("call-1");
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getTenantId()).isEqualTo(TENANT);
        assertThat(stored.get(0).getFieldValuesJson()).contains("offered_refund", "true");
    }

    @Test
    void aFailingSchemaDoesNotPreventAnotherSchemaFromBeingEvaluatedAndStored() {
        schemaService.register(TENANT, "broken-schema", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));
        schemaService.register(TENANT, "working-schema", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        when(gateway.evaluate(any(), anyString()))
                .thenThrow(new IllegalStateException("provider exploded"))
                .thenReturn(new ExtractionResult(Map.of("outcome", "resolved")));
        PostCallAnalysisRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        assertThat(resultRepository.findBySessionId("call-1")).hasSize(1);
    }

    @Test
    void aSchemaWithNoWebhookConfiguredNeverEnqueuesADelivery() {
        schemaService.register(TENANT, "standard-qa", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));
        saveTranscriptEntry("call-1", 1, "customer", "hello");
        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        when(gateway.evaluate(anyList(), anyString())).thenReturn(new ExtractionResult(Map.of("outcome", "resolved")));

        runner(gateway).runForCompletedCall(TENANT, "call-1");

        PostCallAnalysisResult stored = resultRepository.findBySessionId("call-1").get(0);
        assertThat(deliveryRepository.findByResultId(stored.getResultId())).isEmpty();
    }

    @Test
    void aSchemaWithAConfiguredWebhookEnqueuesAPendingDeliveryCarryingTheExtractedFields() {
        schemaService.register(TENANT, "standard-qa", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));
        schemaService.configureWebhookDelivery(TENANT, "standard-qa", "https://api.example.com/hook");
        saveTranscriptEntry("call-1", 1, "customer", "hello");
        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        when(gateway.evaluate(anyList(), anyString())).thenReturn(new ExtractionResult(Map.of("outcome", "resolved")));

        runner(gateway).runForCompletedCall(TENANT, "call-1");

        PostCallAnalysisResult stored = resultRepository.findBySessionId("call-1").get(0);
        List<PostCallAnalysisDelivery> deliveries = deliveryRepository.findByResultId(stored.getResultId());
        assertThat(deliveries).hasSize(1);
        PostCallAnalysisDelivery delivery = deliveries.get(0);
        assertThat(delivery.getStatus()).isEqualTo(PostCallAnalysisDeliveryStatus.PENDING);
        assertThat(delivery.getWebhookUrl()).isEqualTo("https://api.example.com/hook");
        assertThat(delivery.getTenantId()).isEqualTo(TENANT);
        assertThat(delivery.getPayloadJson())
                .contains("resultId", stored.getResultId())
                .contains("outcome", "resolved");
    }

    @Test
    void disabledSchemasAreNotEvaluated() {
        schemaService.register(TENANT, "standard-qa", null, List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())
        ));
        schemaService.disable(TENANT, "standard-qa");
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        PostCallExtractionGateway gateway = mock(PostCallExtractionGateway.class);
        PostCallAnalysisRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verifyNoInteractions(gateway);
    }

    private void saveTranscriptEntry(String sessionId, int sequence, String speaker, String text) {
        transcriptEntryRepository.save(new CallTranscriptEntry(sessionId, sequence, speaker, text));
    }

    private PostCallAnalysisRunner runner(PostCallExtractionGateway gateway) {
        return new PostCallAnalysisRunner(
                schemaService, gateway, transcriptEntryRepository, resultRepository, deliveryRepository, objectMapper);
    }
}
