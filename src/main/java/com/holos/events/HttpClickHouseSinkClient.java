package com.holos.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.ClickHouseRelayProperties;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Talks to ClickHouse's plain HTTP interface (port 8123, see {@code infra/docker-compose.yml}'s
 * {@code clickhouse} service) rather than pulling in a JDBC driver — the same "a plain HTTP client
 * over a vendor SDK" choice already made for {@code HttpTwilioOutboundCallClient}/
 * {@code CoreBankingHttpGateway}, and one dependency lighter for an analytics sink that only ever
 * needs to send one kind of request.
 *
 * <p>{@code @ConditionalOnProperty} rather than always registering this bean: when the relay is
 * disabled there is nothing to configure a working ClickHouse URL for, and no reason to construct
 * an {@link HttpClient} that will never be used.
 */
@Component
@ConditionalOnProperty(prefix = "agent.clickhouse-relay", name = "enabled", havingValue = "true")
public class HttpClickHouseSinkClient implements ClickHouseSinkClient {

    private static final DateTimeFormatter CLICKHOUSE_DATETIME64 =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneOffset.UTC);

    private final ObjectMapper objectMapper;
    private final ClickHouseRelayProperties properties;
    private final HttpClient httpClient;

    public HttpClickHouseSinkClient(ObjectMapper objectMapper, ClickHouseRelayProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public void insert(List<CallEventRow> rows) {
        if (rows.isEmpty()) {
            return;
        }
        String body = rows.stream().map(this::toJsonLine).collect(Collectors.joining("\n"));
        String query = "INSERT INTO " + properties.getDatabase() + ".call_events FORMAT JSONEachRow";
        URI uri = URI.create(properties.getUrl() + "/?query=" + URLEncoder.encode(query, StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(properties.getInsertTimeout())
                .header("X-ClickHouse-User", properties.getUsername())
                .header("X-ClickHouse-Key", properties.getPassword())
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ClickHouseSinkException(
                        "ClickHouse insert failed with status " + response.statusCode() + ": " + response.body());
            }
        } catch (IOException exception) {
            throw new ClickHouseSinkException("Unable to reach ClickHouse", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ClickHouseSinkException("ClickHouse insert interrupted", exception);
        }
    }

    private String toJsonLine(CallEventRow row) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("event_id", row.eventId());
        fields.put("tenant_id", row.tenantId() == null ? "" : row.tenantId());
        fields.put("call_id", row.callId());
        fields.put("event_type", row.eventType());
        fields.put("occurred_at", CLICKHOUSE_DATETIME64.format(row.occurredAt()));
        fields.put("payload", row.payloadJson());
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (JsonProcessingException exception) {
            throw new ClickHouseSinkException("Unable to serialize call event row " + row.eventId(), exception);
        }
    }
}
