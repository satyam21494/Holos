package com.holos.postcall.extraction;

import com.holos.postcall.AnalysisField;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * The only path by which a model may populate a post-call analysis result, and the place every
 * safety property is enforced — the same role {@code IntentInferenceGateway} plays for intent
 * inference, applied to a different closed vocabulary (a schema's declared fields instead of a
 * fixed enum of intents).
 *
 * <p>The rules:
 * <ul>
 *   <li><b>Opt-in.</b> With the default {@code disabled} provider, no model is ever consulted and
 *       every result is empty.</li>
 *   <li><b>One call per evaluation.</b> No retry loop.</li>
 *   <li><b>Bounded input.</b> The transcript is truncated to a configured length before it leaves
 *       the process.</li>
 *   <li><b>Hard timeout.</b> A slow provider is abandoned and the result is empty rather than the
 *       call blocking indefinitely.</li>
 *   <li><b>Closed vocabulary, per field.</b> A value for a key the schema never declared is
 *       discarded. A value that does not parse as its field's declared type (a non-{@code
 *       true}/{@code false} boolean, a non-numeric number, a selector value outside its declared
 *       option list) is discarded — that single field, not the whole result.</li>
 *   <li><b>Fails safe.</b> Any exception degrades to an empty result, never propagates.</li>
 * </ul>
 */
@Service
@EnableConfigurationProperties(PostCallExtractionProperties.class)
public class PostCallExtractionGateway {

    private static final Logger log = LoggerFactory.getLogger(PostCallExtractionGateway.class);

    private final PostCallExtractionPort port;
    private final PostCallExtractionProperties properties;
    private final ExecutorService executor;

    @Autowired
    public PostCallExtractionGateway(PostCallExtractionPort port, PostCallExtractionProperties properties) {
        this(port, properties, Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "post-call-extraction");
            thread.setDaemon(true);
            return thread;
        }));
    }

    PostCallExtractionGateway(
            PostCallExtractionPort port, PostCallExtractionProperties properties, ExecutorService executor
    ) {
        this.port = port;
        this.properties = properties;
        this.executor = executor;
    }

    /** Returns the validated result, or an empty one. Never throws. */
    public ExtractionResult evaluate(List<AnalysisField> fields, String redactedTranscript) {
        if ("disabled".equalsIgnoreCase(properties.getProvider()) || fields.isEmpty()) {
            return new ExtractionResult(Map.of(), fields.stream().noneMatch(AnalysisField::required));
        }

        ExtractionEvaluationRequest request = new ExtractionEvaluationRequest(
                truncate(redactedTranscript, properties.getMaxTranscriptCharacters()), fields);

        Optional<ExtractionProposal> proposal = callWithinBudget(request);
        if (proposal.isEmpty()) {
            return new ExtractionResult(Map.of(), fields.stream().noneMatch(AnalysisField::required));
        }

        var values = validate(fields, proposal.get().values());
        boolean valid = fields.stream().filter(AnalysisField::required).allMatch(f -> values.containsKey(f.key()));
        return new ExtractionResult(values, valid);
    }

    private Optional<ExtractionProposal> callWithinBudget(ExtractionEvaluationRequest request) {
        Callable<Optional<ExtractionProposal>> task = () -> port.extract(request);
        Future<Optional<ExtractionProposal>> future = executor.submit(task);
        try {
            return future.get(properties.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return Optional.empty();
        } catch (Exception exception) {
            // Timeouts and provider failures are ordinary: degrade, never propagate.
            future.cancel(true);
            log.debug("Post-call extraction unavailable, returning an empty result.");
            return Optional.empty();
        }
    }

    private Map<String, String> validate(List<AnalysisField> fields, Map<String, String> proposed) {
        Map<String, String> validated = new HashMap<>();
        for (AnalysisField field : fields) {
            String raw = proposed.get(field.key());
            if (raw == null) {
                continue;
            }
            validateOne(field, raw.strip()).ifPresent(value -> validated.put(field.key(), value));
        }
        return validated;
    }

    private Optional<String> validateOne(AnalysisField field, String raw) {
        if (raw.isBlank()) {
            return Optional.empty();
        }
        if (field.constraints() != null) {
            var c = field.constraints();
            if (field.type() == com.holos.postcall.AnalysisFieldType.TEXT) {
                int length = raw.codePointCount(0, raw.length());
                if (c.minLength() != null && length < c.minLength() || c.maxLength() != null && length > c.maxLength()) return Optional.empty();
            }
            if (field.type() == com.holos.postcall.AnalysisFieldType.NUMBER) {
                try {
                    double number = Double.parseDouble(raw);
                    if (!Double.isFinite(number) || c.minimum() != null && number < c.minimum()
                            || c.maximum() != null && number > c.maximum()) return Optional.empty();
                } catch (NumberFormatException e) { return Optional.empty(); }
            }
        }
        return switch (field.type()) {
            case BOOLEAN -> {
                String lower = raw.toLowerCase(Locale.ROOT);
                yield "true".equals(lower) || "false".equals(lower) ? Optional.of(lower) : Optional.empty();
            }
            case NUMBER -> {
                try {
                    double value = Double.parseDouble(raw);
                    yield Double.isFinite(value) ? Optional.of(raw) : Optional.empty();
                } catch (NumberFormatException exception) {
                    yield Optional.empty();
                }
            }
            case TEXT -> Optional.of(raw.length() <= 500 ? raw : raw.substring(0, 500));
            case SELECTOR -> field.options().contains(raw) ? Optional.of(raw) : Optional.empty();
        };
    }

    private String truncate(String value, int maxCharacters) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxCharacters ? value : value.substring(0, maxCharacters);
    }
}
