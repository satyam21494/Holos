package com.holos.controller;

import com.holos.agent.AgentVersionPromotionException;
import com.holos.agent.AgentVersionReviewRequiredException;
import com.holos.agent.AgentVersionRevisionConflictException;
import com.holos.agent.FlowGraphValidationException;
import com.holos.bankapi.BankApiException;
import com.holos.auth.CustomerAuthenticationException;
import com.holos.conductor.AgentDraftUnavailableException;
import com.holos.domain.CallSessionOperatorStateException;
import com.holos.vibe.VibeFlowGenerationStateException;
import com.holos.vibe.VibeFlowGenerationUnavailableException;
import com.holos.knowledgebase.UrlFetchException;
import com.holos.provider.telephony.CredentialEncryptionUnavailableException;
import com.holos.sessions.TranscriptEncryptionUnavailableException;
import com.holos.tenant.context.TenantAccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import com.holos.voice.TwilioApiException;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request validation failed.");
        List<String> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        problem.setProperty("errors", errors);
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request validation failed.");
        List<String> errors = exception.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .toList();
        problem.setProperty("errors", errors);
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableMessage(HttpMessageNotReadableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, unreadableDetail(exception));
        decorate(problem);
        return problem;
    }

    /**
     * Most unreadable bodies are just malformed JSON and get the generic message. Two cases are
     * worth being specific about, because the author can act on them: a field the server does not
     * support (flow graph records reject unknown properties on purpose, so a setting that would
     * never run is refused instead of silently dropped), and a value one of our own records refused.
     * Only names and messages we authored are echoed, never the request body.
     */
    private static String unreadableDetail(HttpMessageNotReadableException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException unknown) {
            StringBuilder path = new StringBuilder();
            for (var reference : unknown.getPath()) {
                if (reference.getFieldName() != null) {
                    path.append(path.length() == 0 ? "" : ".").append(reference.getFieldName());
                } else {
                    path.append('[').append(reference.getIndex()).append(']');
                }
            }
            return "Unsupported field '" + unknown.getPropertyName() + "' at " + path
                    + ". It is not part of the supported contract, so it was not saved.";
        }
        if (cause instanceof com.fasterxml.jackson.databind.exc.ValueInstantiationException invalid
                && invalid.getCause() instanceof IllegalArgumentException rejected
                && invalid.getType() != null
                && invalid.getType().getRawClass().getName().startsWith("com.holos.agent.")
                && rejected.getMessage() != null) {
            return rejected.getMessage();
        }
        return "Malformed request body.";
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ProblemDetail handleMissingParameter(MissingServletRequestParameterException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Missing request parameter: " + exception.getParameterName()
        );
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ProblemDetail handleUnsupportedMethod(HttpRequestMethodNotSupportedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method is not supported for this endpoint."
        );
        problem.setProperty(HttpHeaders.ALLOW, exception.getSupportedHttpMethods());
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(TenantAccessDeniedException.class)
    ProblemDetail handleTenantAccessDenied(TenantAccessDeniedException exception) {
        // Deliberately does not echo the requested tenant id, so this cannot be used to probe
        // which tenants exist on the platform.
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, exception.getMessage());
        problem.setTitle("Tenant access denied");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    ProblemDetail handleNotFound(EntityNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleIllegalArgument(IllegalArgumentException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLocking(OptimisticLockingFailureException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Concurrent update conflict");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(FlowGraphValidationException.class)
    ProblemDetail handleFlowGraphValidation(FlowGraphValidationException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setTitle("Invalid conversation flow graph");
        decorate(problem);
        return problem;
    }

    /** Malformed, SSRF-blocked, and genuine upstream-fetch failures are lumped into one exception
     * type at the source ({@code SafeUrlFetcher}) with no failure-kind field to switch on — unlike
     * {@link BankApiException}. All of them are actionable the same way from a caller's side ("try a
     * different URL"), so all map to 400 rather than guessing at a finer split the exception doesn't
     * carry. */
    @ExceptionHandler(UrlFetchException.class)
    ProblemDetail handleUrlFetch(UrlFetchException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setTitle("Could not fetch URL");
        decorate(problem);
        return problem;
    }

    /**
     * Narrower than a blanket {@code IllegalStateException} handler on purpose: several services
     * (e.g. {@code QaRubricService}, {@code PostCallAnalysisSchemaService}) throw plain
     * {@code IllegalStateException} for genuine internal failures — a JSON payload that fails to
     * deserialize — and those must stay a 500, not be reported to a caller as a 409 conflict they
     * could do something about. {@link AgentVersionPromotionException} is the one case that
     * actually is a client-facing conflict (an archived version, or promotion moving backward), so
     * {@code AgentVersion.promoteTo} throws that specific subclass rather than the raw type.
     */
    @ExceptionHandler(AgentVersionRevisionConflictException.class)
    ProblemDetail handleRevisionConflict(AgentVersionRevisionConflictException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Version changed elsewhere");
        problem.setProperty("currentRevision", exception.getCurrentRevision());
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(AgentVersionReviewRequiredException.class)
    ProblemDetail handleReviewRequired(AgentVersionReviewRequiredException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Review required before production");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(AgentVersionPromotionException.class)
    ProblemDetail handleAgentVersionPromotion(AgentVersionPromotionException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        decorate(problem);
        return problem;
    }

    /** 503, not 500: the request was well formed and the caller did nothing wrong — the deployment
     * is missing {@code PROVIDER_CREDENTIAL_ENCRYPTION_KEY}, and saying so is what lets an operator
     * fix it in one step instead of reading a stack trace. */
    @ExceptionHandler(CredentialEncryptionUnavailableException.class)
    ProblemDetail handleCredentialEncryptionUnavailable(CredentialEncryptionUnavailableException exception) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("Credential encryption is not configured");
        decorate(problem);
        return problem;
    }

    /** 503, not 500: same reasoning as {@link #handleCredentialEncryptionUnavailable} -- the
     * deployment is missing {@code TRANSCRIPT_ENCRYPTION_KEY}, not something the caller did
     * wrong. */
    @ExceptionHandler(TranscriptEncryptionUnavailableException.class)
    ProblemDetail handleTranscriptEncryptionUnavailable(TranscriptEncryptionUnavailableException exception) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("Transcript encryption is not configured");
        decorate(problem);
        return problem;
    }

    /** 503, not 500 or a silent no-op: the request was well formed, but this deployment has no
     * {@code agent.conductor.draft.provider} configured (or the configured one is rejecting every
     * call) — telling the caller precisely that is what lets them either configure it or fall back
     * to building the agent by hand. */
    @ExceptionHandler(AgentDraftUnavailableException.class)
    ProblemDetail handleAgentDraftUnavailable(AgentDraftUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("Agent drafting is not configured");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(VibeFlowGenerationUnavailableException.class)
    ProblemDetail handleVibeGenerationUnavailable(VibeFlowGenerationUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setTitle("Vibe Studio is unavailable");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(VibeFlowGenerationStateException.class)
    ProblemDetail handleVibeGenerationState(VibeFlowGenerationStateException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Vibe proposal state conflict");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(CallSessionOperatorStateException.class)
    ProblemDetail handleCallSessionOperatorState(CallSessionOperatorStateException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Live call operator state conflict");
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(TwilioApiException.class)
    ProblemDetail handleTwilioApi(TwilioApiException exception) {
        HttpStatus status = exception.getStatusCode() == 401
                ? HttpStatus.BAD_GATEWAY
                : HttpStatus.BAD_GATEWAY;
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setTitle("Twilio API error");
        problem.setProperty("providerStatus", exception.getStatusCode());
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(BankApiException.class)
    ProblemDetail handleBankApi(BankApiException exception) {
        HttpStatus status = switch (exception.getFailure()) {
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case CONFIGURATION, RATE_LIMITED, UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case AUTHENTICATION, REJECTED, INVALID_RESPONSE -> HttpStatus.BAD_GATEWAY;
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setTitle("Core banking API error");
        problem.setProperty("failure", exception.getFailure());
        problem.setProperty("operation", exception.getOperation());
        if (exception.getProviderStatus() != null) {
            problem.setProperty("providerStatus", exception.getProviderStatus());
        }
        decorate(problem);
        return problem;
    }

    @ExceptionHandler(CustomerAuthenticationException.class)
    ProblemDetail handleCustomerAuthentication(CustomerAuthenticationException exception) {
        HttpStatus status = switch (exception.getCode()) {
            case "AUTHENTICATION_EXPIRED" -> HttpStatus.UNAUTHORIZED;
            case "STEP_UP_NOT_ALLOWED" -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.CONFLICT;
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setTitle("Customer authentication error");
        problem.setProperty("code", exception.getCode());
        decorate(problem);
        return problem;
    }

    private void decorate(ProblemDetail problem) {
        problem.setType(URI.create("https://holos.local/problems/" + problem.getStatus()));
        problem.setProperty("timestamp", Instant.now());
        String correlationId = MDC.get("correlationId");
        if (correlationId != null) {
            problem.setProperty("correlationId", correlationId);
        }
    }
}
