package com.holos.postcall;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.postcall.extraction.ExtractionResult;
import com.holos.postcall.extraction.PostCallExtractionGateway;
import com.holos.sessions.CallTranscriptEntryRepository;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The {@code CallCompleted} listener: what actually runs a tenant's registered post-call analysis
 * schemas against a call that just ended. {@code BankingVoiceAgentService.endSession()} calls this
 * directly, right where {@code CallCompleted} is published — a real in-process reaction, not yet a
 * generic pub-sub dispatch, because there is exactly one kind of listener this event needs today.
 *
 * <p>Most tenants have registered no schema at all, and that is the common, cheap path: this method
 * loads the tenant's enabled schemas first and returns immediately if there are none, never touching
 * the transcript store or the extraction gateway.
 *
 * <p><b>Deliberately synchronous, and that is a named, real limitation, not an oversight.</b> A call
 * ending should not block on model inference, and {@link PostCallExtractionGateway} is already
 * timeout-bounded specifically so this doesn't hang — but a real (non-disabled) provider taking the
 * full configured timeout still adds that long to {@code endSession()} before it returns. Moving this
 * off the call-teardown path (a scheduled poller over completed sessions, or genuine async dispatch
 * with its own transaction) is future work, not attempted here; with the shipped
 * {@code disabled} extraction provider this returns immediately regardless.
 */
@Service
public class PostCallAnalysisRunner {

    private static final Logger log = LoggerFactory.getLogger(PostCallAnalysisRunner.class);

    private final PostCallAnalysisSchemaService schemaService;
    private final PostCallExtractionGateway extractionGateway;
    private final CallTranscriptEntryRepository transcriptEntryRepository;
    private final PostCallAnalysisResultRepository resultRepository;
    private final PostCallAnalysisDeliveryRepository deliveryRepository;
    private final ObjectMapper objectMapper;

    public PostCallAnalysisRunner(
            PostCallAnalysisSchemaService schemaService,
            PostCallExtractionGateway extractionGateway,
            CallTranscriptEntryRepository transcriptEntryRepository,
            PostCallAnalysisResultRepository resultRepository,
            PostCallAnalysisDeliveryRepository deliveryRepository,
            ObjectMapper objectMapper
    ) {
        this.schemaService = schemaService;
        this.extractionGateway = extractionGateway;
        this.transcriptEntryRepository = transcriptEntryRepository;
        this.resultRepository = resultRepository;
        this.deliveryRepository = deliveryRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Evaluates every enabled schema the tenant has registered against the given call's transcript,
     * storing one {@link PostCallAnalysisResult} per schema. Never throws — a failure evaluating one
     * schema is logged and does not prevent the next schema from running, the same "a provider that
     * throws must not take the call down with it" discipline {@code HumanHandoffService} already
     * applies to its own risky call.
     */
    public void runForCompletedCall(String tenantId, String sessionId) {
        List<PostCallAnalysisSchema> schemas = schemaService.listForTenant(tenantId).stream()
                .filter(PostCallAnalysisSchema::isEnabled)
                .toList();
        if (schemas.isEmpty()) {
            return;
        }

        String transcript = loadTranscript(sessionId);
        for (PostCallAnalysisSchema schema : schemas) {
            try {
                evaluateOne(tenantId, sessionId, schema, transcript);
            } catch (RuntimeException exception) {
                log.warn(
                        "Post-call analysis failed for session={} schema={}",
                        sessionId, schema.getName(), exception
                );
            }
        }
    }

    private void evaluateOne(String tenantId, String sessionId, PostCallAnalysisSchema schema, String transcript) {
        ExtractionResult result = extractionGateway.evaluate(schemaService.readFields(schema), transcript);
        PostCallAnalysisResult entity = new PostCallAnalysisResult(
                tenantId, sessionId, schema.getSchemaId(), writeJson(result.fieldValues()));
        entity.setValidationPassed(result.validationPassed());
        resultRepository.save(entity);

        if (result.validationPassed() && schema.getWebhookUrl() != null && !schema.getWebhookUrl().isBlank()) {
            enqueueDelivery(entity, schema, result);
        }
    }

    /**
     * Queues a delivery row rather than calling the webhook here: an actual HTTP call belongs to
     * {@link PostCallAnalysisDeliveryRelay}'s own scheduled, retryable path, not this
     * already-synchronous call-teardown path — the same reasoning that keeps this class from calling
     * a slow provider without a bound in the first place.
     */
    private void enqueueDelivery(PostCallAnalysisResult result, PostCallAnalysisSchema schema, ExtractionResult extracted) {
        deliveryRepository.save(new PostCallAnalysisDelivery(
                result.getResultId(), result.getTenantId(), schema.getWebhookUrl(),
                writeJson(deliveryPayload(result, schema, extracted))
        ));
    }

    private ObjectNode deliveryPayload(
            PostCallAnalysisResult result, PostCallAnalysisSchema schema, ExtractionResult extracted
    ) {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("resultId", result.getResultId());
        payload.put("sessionId", result.getSessionId());
        payload.put("schemaId", schema.getSchemaId());
        payload.put("schemaName", schema.getName());
        payload.put("evaluatedAt", result.getEvaluatedAt().toString());
        payload.putPOJO("fieldValues", extracted.fieldValues());
        return payload;
    }

    private String loadTranscript(String sessionId) {
        return transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId).stream()
                .map(entry -> entry.getSpeaker() + ": " + entry.getRedactedText())
                .collect(Collectors.joining("\n"));
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize post-call analysis data.", exception);
        }
    }
}
