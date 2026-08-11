package com.bankvoiceagent.bankapi;

import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "http")
public class CoreBankingHttpGateway {

    private static final Logger log = LoggerFactory.getLogger(CoreBankingHttpGateway.class);
    private static final String CORRELATION_HEADER = "X-Correlation-Id";
    private static final String REQUEST_ID_HEADER = "X-Request-Id";

    private final RestClient restClient;
    private final BankApiAuthenticator authenticator;
    private final BankApiProperties properties;
    private final MeterRegistry meterRegistry;

    public CoreBankingHttpGateway(
            @Qualifier("bankApiRestClient") RestClient restClient,
            BankApiAuthenticator authenticator,
            BankApiProperties properties,
            MeterRegistry meterRegistry
    ) {
        this.restClient = restClient;
        this.authenticator = authenticator;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public JsonNode get(
            String operation,
            String path,
            Map<String, ?> pathVariables,
            Map<String, ?> queryParameters
    ) {
        RequestContext context = requestContext(Map.of());
        return execute(operation, () -> restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(path);
                    queryParameters.forEach(uriBuilder::queryParam);
                    return uriBuilder.build(pathVariables);
                })
                .headers(headers -> applyHeaders(headers, context))
                .accept(MediaType.APPLICATION_JSON));
    }

    public JsonNode post(
            String operation,
            String path,
            Map<String, ?> pathVariables,
            Object body,
            Map<String, String> additionalHeaders
    ) {
        RequestContext context = requestContext(additionalHeaders);
        return execute(operation, () -> restClient.post()
                .uri(uriBuilder -> uriBuilder.path(path).build(pathVariables))
                .headers(headers -> applyHeaders(headers, context))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body));
    }

    private JsonNode execute(
            String operation,
            Supplier<RestClient.RequestHeadersSpec<?>> requestFactory
    ) {
        int maxAttempts = properties.getHttp().getMaxAttempts();
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Timer.Sample sample = Timer.start(meterRegistry);
            try {
                JsonNode response = requestFactory.get().retrieve().body(JsonNode.class);
                if (response == null || response.isNull()) {
                    throw invalidResponse(operation, "Bank API returned an empty response.");
                }
                record(sample, operation, "success");
                return response;
            } catch (RestClientResponseException exception) {
                int status = exception.getStatusCode().value();
                record(sample, operation, "http_error");
                if (status == 401 && authenticator.usesOAuth2()) {
                    authenticator.invalidateAccessToken();
                }
                if (attempt < maxAttempts && retryable(status)) {
                    logRetry(operation, attempt, status);
                    backoff(attempt);
                    continue;
                }
                throw mapHttpError(operation, status, exception);
            } catch (ResourceAccessException exception) {
                record(sample, operation, "io_error");
                if (attempt < maxAttempts) {
                    logRetry(operation, attempt, null);
                    backoff(attempt);
                    continue;
                }
                throw new BankApiException(
                        BankApiFailure.TIMEOUT,
                        operation,
                        null,
                        "Core banking service did not respond in time.",
                        exception
                );
            } catch (BankApiException exception) {
                record(sample, operation, "invalid_response");
                throw exception;
            } catch (RestClientException exception) {
                record(sample, operation, "client_error");
                if (attempt < maxAttempts) {
                    logRetry(operation, attempt, null);
                    backoff(attempt);
                    continue;
                }
                throw new BankApiException(
                        BankApiFailure.UNAVAILABLE,
                        operation,
                        null,
                        "Core banking service is unavailable.",
                        exception
                );
            }
        }
        throw new IllegalStateException("Unreachable bank API retry state.");
    }

    private RequestContext requestContext(Map<String, String> additionalHeaders) {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        return new RequestContext(correlationId, UUID.randomUUID().toString(), Map.copyOf(additionalHeaders));
    }

    private void applyHeaders(HttpHeaders headers, RequestContext context) {
        headers.set(CORRELATION_HEADER, context.correlationId());
        headers.set(REQUEST_ID_HEADER, context.requestId());
        headers.set("X-Channel", properties.getChannel());
        context.additionalHeaders().forEach(headers::set);
        authenticator.apply(headers);
    }

    private void record(Timer.Sample sample, String operation, String outcome) {
        sample.stop(Timer.builder("bank.api.client.requests")
                .description("Core banking API request latency")
                .tag("operation", operation)
                .tag("outcome", outcome)
                .register(meterRegistry));
    }

    private boolean retryable(int status) {
        return (status == 401 && authenticator.usesOAuth2())
                || status == 408
                || status == 429
                || status >= 500;
    }

    private void logRetry(String operation, int attempt, Integer status) {
        if (status == null) {
            log.warn("Retrying bank API operation={} completedAttempt={}", operation, attempt);
        } else {
            log.warn(
                    "Retrying bank API operation={} completedAttempt={} providerStatus={}",
                    operation,
                    attempt,
                    status
            );
        }
    }

    private void backoff(int completedAttempt) {
        Duration configured = properties.getHttp().getRetryBackoff();
        long multiplier = 1L << Math.min(completedAttempt - 1, 4);
        long delayMillis = Math.multiplyExact(configured.toMillis(), multiplier);
        if (delayMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BankApiException(
                    BankApiFailure.UNAVAILABLE,
                    "retry",
                    null,
                    "Bank API retry was interrupted.",
                    exception
            );
        }
    }

    private BankApiException mapHttpError(
            String operation,
            int status,
            RestClientResponseException cause
    ) {
        BankApiFailure failure;
        String message;
        if (status == 401 || status == 403) {
            failure = BankApiFailure.AUTHENTICATION;
            message = "Core banking service authentication failed.";
        } else if (status == 408) {
            failure = BankApiFailure.TIMEOUT;
            message = "Core banking service timed out.";
        } else if (status == 429) {
            failure = BankApiFailure.RATE_LIMITED;
            message = "Core banking service rate limit was reached.";
        } else if (status >= 500) {
            failure = BankApiFailure.UNAVAILABLE;
            message = "Core banking service is unavailable.";
        } else {
            failure = BankApiFailure.REJECTED;
            message = "Core banking service rejected the request.";
        }
        return new BankApiException(failure, operation, status, message, cause);
    }

    private BankApiException invalidResponse(String operation, String message) {
        return new BankApiException(BankApiFailure.INVALID_RESPONSE, operation, message);
    }

    private record RequestContext(
            String correlationId,
            String requestId,
            Map<String, String> additionalHeaders
    ) {
    }
}
