package com.holos.metering;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Forwards usage to OpenMeter's ingest API. Disabled by default —
 * {@code agent.metering.provider=openmeter} switches it on.
 *
 * <p>Ingest is CloudEvents-shaped, per OpenMeter's published API. A failed forward is logged and
 * swallowed here rather than thrown: {@link UsageRecorder} is the resilience boundary, and a billing
 * platform being briefly unreachable must never be the reason a live call fails or a session cannot
 * end cleanly. The local ledger entry is written regardless of whether this call succeeds.
 */
@Component
@EnableConfigurationProperties(OpenMeterProperties.class)
@ConditionalOnProperty(name = "agent.metering.provider", havingValue = "openmeter")
public class OpenMeterClient implements MeteringPort {

    private static final Logger log = LoggerFactory.getLogger(OpenMeterClient.class);
    private static final String EVENT_SOURCE = "holos-voice-agent";

    private final OpenMeterProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenMeterClient(OpenMeterProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build());
    }

    OpenMeterClient(OpenMeterProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public void record(UsageEvent event) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + "/api/v1/events"))
                    .header("Content-Type", "application/cloudevents+json")
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .timeout(properties.getTimeout())
                    .POST(HttpRequest.BodyPublishers.ofString(cloudEventJson(event)))
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                log.warn(
                        "OpenMeter rejected a usage event tenantId={} callId={} status={}",
                        event.tenantId(), event.callId(), response.statusCode()
                );
            }
        } catch (Exception exception) {
            // Never let a metering-provider outage take down call handling.
            log.warn(
                    "Failed to forward usage to OpenMeter tenantId={} callId={} component={}: {}",
                    event.tenantId(), event.callId(), event.component(), exception.getMessage()
            );
        }
    }

    private String cloudEventJson(UsageEvent event) {
        ObjectNode data = objectMapper.createObjectNode();
        data.put("call_id", event.callId());
        data.put("component", event.component().name());
        data.put("quantity", event.quantity());
        data.put("unit", event.unit());

        ObjectNode cloudEvent = objectMapper.createObjectNode();
        cloudEvent.put("id", UUID.randomUUID().toString());
        cloudEvent.put("specversion", "1.0");
        cloudEvent.put("source", EVENT_SOURCE);
        cloudEvent.put("type", "usage." + event.component().name().toLowerCase(java.util.Locale.ROOT));
        cloudEvent.put("subject", event.tenantId());
        cloudEvent.put("time", event.occurredAt().toString());
        cloudEvent.set("data", data);
        return cloudEvent.toString();
    }
}
