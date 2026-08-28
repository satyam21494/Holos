package com.holos.realtime;

import com.holos.bankapi.BankApiException;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationException;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.EscalationReason;
import com.holos.observability.OperationalMetrics;
import com.holos.service.CustomerAuthService;
import com.holos.service.ToolCallResult;
import com.holos.service.WorkflowToolRouter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.realtime.provider", havingValue = "openai")
public class OpenAiRealtimeSessionClient implements RealtimeSessionClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiRealtimeSessionClient.class);

    private final AgentProperties properties;
    private final ObjectMapper objectMapper;
    private final WorkflowToolRouter workflowToolRouter;
    private final CustomerAuthService customerAuthService;
    private final OperationalMetrics operationalMetrics;
    private final HttpClient httpClient;
    private final ConcurrentMap<String, WebSocket> sockets = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, CallSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Consumer<RealtimeOutputEvent>> outputSinks = new ConcurrentHashMap<>();
    private final TurnCoordinator turnCoordinator;
    private final ConcurrentMap<String, Queue<JsonNode>> pendingEvents = new ConcurrentHashMap<>();

    public OpenAiRealtimeSessionClient(
            AgentProperties properties,
            ObjectMapper objectMapper,
            WorkflowToolRouter workflowToolRouter,
            CustomerAuthService customerAuthService
    ) {
        this(properties, objectMapper, workflowToolRouter, customerAuthService, null, null);
    }

    @Autowired

    public OpenAiRealtimeSessionClient(
            AgentProperties properties,
            ObjectMapper objectMapper,
            WorkflowToolRouter workflowToolRouter,
            CustomerAuthService customerAuthService,
            OperationalMetrics operationalMetrics,
            TurnCoordinator turnCoordinator
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.workflowToolRouter = workflowToolRouter;
        this.customerAuthService = customerAuthService;
        this.operationalMetrics = operationalMetrics;
        this.turnCoordinator = turnCoordinator;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public void startSession(CallSession session, String systemInstructions) {
        InstantSample sample = InstantSample.start();
        String apiKey = properties.getRealtime().getOpenaiApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            recordProvider(sample, "missing_api_key");
            throw new IllegalStateException("OPENAI_API_KEY is required when REALTIME_PROVIDER=openai");
        }

        sessions.put(session.getSessionId(), session);
        String model = resolveModel(session);
        URI endpoint = URI.create(properties.getRealtime().getOpenaiUrl() + "?model=" + model);

        httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + apiKey)
                .buildAsync(endpoint, new Listener(session.getSessionId(), systemInstructions, model))
                .whenComplete((socket, error) -> {
                    if (error != null) {
                        recordProvider(sample, "connect_failure");
                        log.error("Unable to connect to OpenAI Realtime session={}", session.getSessionId(), error);
                        emit(session.getSessionId(), new RealtimeOutputEvent("error", "OpenAI Realtime connection failed"));
                    } else {
                        recordProvider(sample, "success");
                        sockets.put(session.getSessionId(), socket);
                        flushPending(session.getSessionId(), socket);
                        log.info("Connected to OpenAI Realtime session={} model={}", session.getSessionId(), model);
                    }
                });
    }

    /** {@code AgentVersion.llmModel}, resolved onto {@link CallSession#getLlmModel()} by
     * {@code BankingVoiceAgentService.resolveSystemInstructions} before this ever runs, wins over
     * the platform-wide {@code agent.realtime.openai-model} default -- the actual fix for the
     * long-standing gap where that field was captured on every agent version but nothing in the
     * runtime ever read it back. Blank/null (a version that never set one, or a session that never
     * resolved to a tenant agent version at all -- the platform-default banking demo path) falls
     * back to the platform default exactly as before this existed. */
    private String resolveModel(CallSession session) {
        String perAgentModel = session.getLlmModel();
        return perAgentModel != null && !perAgentModel.isBlank()
                ? perAgentModel
                : properties.getRealtime().getOpenaiModel();
    }

    @Override
    public void sendAgentText(CallSession session, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        send(session.getSessionId(), responseForExactText(text));
    }

    @Override
    public void sendAudio(String sessionId, String base64Audio) {
        if (base64Audio == null || base64Audio.isBlank()) {
            return;
        }
        ObjectNode event = objectMapper.createObjectNode();
        event.put("type", "input_audio_buffer.append");
        event.put("audio", base64Audio);
        send(sessionId, event);
    }

    @Override
    public void bindOutput(String sessionId, Consumer<RealtimeOutputEvent> outputSink) {
        outputSinks.put(sessionId, outputSink);
    }

    @Override
    public void unbindOutput(String sessionId) {
        outputSinks.remove(sessionId);
    }

    @Override
    public void endSession(CallSession session) {
        WebSocket socket = sockets.remove(session.getSessionId());
        sessions.remove(session.getSessionId());
        outputSinks.remove(session.getSessionId());
        pendingEvents.remove(session.getSessionId());
        if (socket != null) {
            socket.sendClose(WebSocket.NORMAL_CLOSURE, "call ended");
        }
        log.info("OpenAI realtime session ended session={}", session.getSessionId());
    }

    private ObjectNode sessionUpdate(String systemInstructions, String model) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("type", "session.update");
        ObjectNode session = root.putObject("session");
        session.put("type", "realtime");
        session.put("model", model);
        session.putArray("output_modalities").add("audio");
        session.put("instructions", systemInstructions);

        ObjectNode audio = session.putObject("audio");
        ObjectNode input = audio.putObject("input");
        input.set("format", audioFormat(properties.getRealtime().getInputAudioFormat()));
        ObjectNode turnDetection = input.putObject("turn_detection");
        turnDetection.put("type", "server_vad");
        turnDetection.put("create_response", true);
        turnDetection.put("interrupt_response", true);

        ObjectNode output = audio.putObject("output");
        output.set("format", audioFormat(properties.getRealtime().getOutputAudioFormat()));
        output.put("voice", properties.getRealtime().getOpenaiVoice());

        ArrayNode tools = session.putArray("tools");
        tools.add(tool("block_card", "Block a lost or stolen card.",
                "The backend enforces customer authentication. Never ask for or include authentication secrets.",
                parameter("reason", "string")));
        tools.add(tool("get_balance", "Retrieve the customer's available account balance.",
                "The backend enforces customer authentication. Never ask for or include authentication secrets.",
                parameter("account_type", "string")));
        tools.add(tool("get_loan_details", "Retrieve the customer's next loan EMI and due date.",
                "The backend enforces customer authentication. Never ask for or include authentication secrets.",
                parameter("loan_type", "string")));
        tools.add(tool("transfer_to_human", "Transfer the caller to a human banking specialist.",
                "Use for fraud, disputes, failed verification, or explicit customer request.",
                parameter("reason", "string")));
        session.put("tool_choice", "auto");
        return root;
    }

    private ObjectNode audioFormat(String configuredFormat) {
        String normalized = configuredFormat == null ? "" : configuredFormat.trim().toLowerCase();
        ObjectNode format = objectMapper.createObjectNode();
        switch (normalized) {
            case "g711_ulaw", "ulaw", "mulaw", "audio/pcmu" -> format.put("type", "audio/pcmu");
            case "g711_alaw", "alaw", "audio/pcma" -> format.put("type", "audio/pcma");
            default -> {
                format.put("type", "audio/pcm");
                format.put("rate", 24000);
            }
        }
        return format;
    }

    private ObjectNode tool(String name, String description, String verification, ToolParameter... toolParameters) {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("type", "function");
        tool.put("name", name);
        tool.put("description", description + " " + verification);
        ObjectNode parameters = tool.putObject("parameters");
        parameters.put("type", "object");
        ObjectNode parameterProperties = parameters.putObject("properties");
        ArrayNode required = parameters.putArray("required");
        for (ToolParameter toolParameter : toolParameters) {
            parameterProperties.putObject(toolParameter.name()).put("type", toolParameter.type());
            required.add(toolParameter.name());
        }
        parameters.put("additionalProperties", false);
        return tool;
    }

    private ToolParameter parameter(String name, String type) {
        return new ToolParameter(name, type);
    }

    private record ToolParameter(String name, String type) {
    }

    private ObjectNode responseForExactText(String text) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("type", "response.create");
        ObjectNode response = root.putObject("response");
        response.putArray("output_modalities").add("audio");
        response.put("instructions", "Speak this exact sentence to the caller: " + text);
        return root;
    }

    private void send(String sessionId, JsonNode event) {
        WebSocket socket = sockets.get(sessionId);
        if (socket == null) {
            pendingEvents.computeIfAbsent(sessionId, ignored -> new ConcurrentLinkedQueue<>()).add(event);
            log.debug("OpenAI Realtime event queued before socket is ready session={} type={}",
                    sessionId, event.path("type").asText());
            WebSocket readySocket = sockets.get(sessionId);
            if (readySocket != null) {
                flushPending(sessionId, readySocket);
            }
            return;
        }
        sendNow(socket, event);
    }

    private void flushPending(String sessionId, WebSocket socket) {
        Queue<JsonNode> queue = pendingEvents.get(sessionId);
        if (queue == null) {
            return;
        }
        JsonNode event;
        while ((event = queue.poll()) != null) {
            sendNow(socket, event);
        }
        pendingEvents.remove(sessionId, queue);
    }

    private void sendNow(WebSocket socket, JsonNode event) {
        InstantSample sample = InstantSample.start();
        try {
            socket.sendText(objectMapper.writeValueAsString(event), true);
            recordProvider(sample, "success");
        } catch (JsonProcessingException ex) {
            recordProvider(sample, "serialization_failure");
            throw new IllegalStateException("Unable to serialize OpenAI Realtime event", ex);
        }
    }

    private void handleEvent(String sessionId, String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            String type = event.path("type").asText();
            switch (type) {
                case "response.audio.delta", "response.output_audio.delta" -> emit(sessionId,
                        new RealtimeOutputEvent("audio", event.path("delta").asText()));
                case "response.audio_transcript.delta", "response.output_audio_transcript.delta",
                        "conversation.item.input_audio_transcription.completed" ->
                        emit(sessionId, new RealtimeOutputEvent("transcript",
                                event.path("delta").asText(event.path("transcript").asText())));
                case "input_audio_buffer.speech_started" -> handleCustomerSpeechStart(sessionId);
                case "input_audio_buffer.speech_stopped" -> {
                    if (turnCoordinator != null) {
                        turnCoordinator.onCustomerSilence(sessionId);
                    }
                }
                case "response.function_call_arguments.done" -> handleToolCall(sessionId, event);
                case "error" -> {
                    recordProvider(InstantSample.start(), "provider_error");
                    log.error("OpenAI Realtime error session={} payload={}", sessionId, payload);
                    emit(sessionId, new RealtimeOutputEvent("error", event.path("error").path("message").asText("OpenAI Realtime error")));
                }
                default -> log.debug("OpenAI Realtime event session={} type={}", sessionId, type);
            }
        } catch (JsonProcessingException ex) {
            recordProvider(InstantSample.start(), "malformed_event");
            log.warn("Ignoring malformed OpenAI Realtime event session={}", sessionId, ex);
        }
    }

    /**
     * The customer started speaking over the agent. Server VAD has already confirmed this is real
     * speech, so the turn is cancelled immediately, the model is told to stop generating, and the
     * transport is told to discard whatever it has already buffered.
     */
    private void handleCustomerSpeechStart(String sessionId) {
        if (turnCoordinator == null) {
            return;
        }
        turnCoordinator.onProviderDetectedSpeechStart(sessionId).ifPresent(interrupted -> {
            log.debug("Barge-in on session={} cancelled agent turn {}", sessionId, interrupted.turnNumber());
            ObjectNode cancel = objectMapper.createObjectNode();
            cancel.put("type", "response.cancel");
            send(sessionId, cancel);
            // Anything already handed to the transport must be dropped, or the customer hears the
            // tail of a response they interrupted.
            emit(sessionId, new RealtimeOutputEvent("interrupted", sessionId));
        });
    }

    private void handleToolCall(String sessionId, JsonNode event) {
        CallSession session = sessions.get(sessionId);
        if (session == null) {
            return;
        }
        String name = event.path("name").asText();
        String callId = event.path("call_id").asText();
        String arguments = event.path("arguments").asText("{}");
        ToolCallResult result = executeTool(session, name, arguments);

        ObjectNode output = objectMapper.createObjectNode();
        output.put("type", "conversation.item.create");
        ObjectNode item = output.putObject("item");
        item.put("type", "function_call_output");
        item.put("call_id", callId);
        ObjectNode resultPayload = objectMapper.createObjectNode();
        resultPayload.put("success", result.success());
        resultPayload.put("message", result.userMessage());
        resultPayload.set("data", objectMapper.valueToTree(result.safePayload()));
        item.put("output", resultPayload.toString());
        send(sessionId, output);

        ObjectNode response = objectMapper.createObjectNode();
        response.put("type", "response.create");
        send(sessionId, response);
    }

    private ToolCallResult executeTool(CallSession session, String name, String arguments) {
        try {
            objectMapper.readTree(arguments);
            if ("transfer_to_human".equals(name)) {
                session.requireEscalation(EscalationReason.CUSTOMER_REQUESTED_AGENT);
                return ToolCallResult.notExecuted("A human specialist will handle this request.");
            }
            CallIntent intent = switch (name) {
                case "block_card" -> CallIntent.CARD_BLOCK;
                case "get_balance" -> CallIntent.BALANCE_INQUIRY;
                case "get_loan_details" -> CallIntent.LOAN_STATUS;
                default -> null;
            };
            if (intent == null) {
                return ToolCallResult.notExecuted("This banking action is not available.");
            }
            ToolCallResult authenticationResult = requireAuthentication(session, intent);
            if (authenticationResult != null) {
                return authenticationResult;
            }
            ToolCallResult result = workflowToolRouter.route(session, intent, arguments);
            if (result.executed()) {
                session.recordToolResult(result.toolName(), result.referenceId());
            }
            return result;
        } catch (JsonProcessingException ex) {
            return ToolCallResult.notExecuted("The banking request arguments were invalid.");
        } catch (CustomerAuthenticationException ex) {
            session.requireEscalation(EscalationReason.VERIFICATION_FAILED);
            return ToolCallResult.notExecuted(
                    "Secure authentication could not be completed. Transfer this call to a customer care specialist."
            );
        } catch (BankApiException ex) {
            session.requireEscalation(EscalationReason.POLICY_BLOCKED);
            log.warn(
                    "Bank API unavailable during realtime tool call session={} operation={} failure={}",
                    session.getSessionId(),
                    ex.getOperation(),
                    ex.getFailure()
            );
            return ToolCallResult.notExecuted(
                    "The banking service is temporarily unavailable. "
                            + "Transfer this call to a customer care specialist."
            );
        }
    }

    private ToolCallResult requireAuthentication(CallSession session, CallIntent intent) {
        String authenticationId = session.getAuthenticationSessionId();
        if (authenticationId == null || authenticationId.isBlank()) {
            session.requireEscalation(EscalationReason.POLICY_BLOCKED);
            return ToolCallResult.notExecuted(
                    "Secure authentication is unavailable. Transfer this call to a customer care specialist."
            );
        }

        CustomerAuthenticationView authentication = customerAuthService.get(authenticationId);
        session.updateAuthentication(authentication);
        if (authentication.status() == AuthenticationStatus.VERIFIED
                && customerAuthService.isVerified(
                        authenticationId,
                        session.getCustomerId(),
                        session.getSessionId()
                )) {
            return null;
        }
        if (customerAuthService.requiresHuman(authentication)) {
            session.requireEscalation(EscalationReason.VERIFICATION_FAILED);
            return ToolCallResult.notExecuted(
                    "Secure authentication was not completed. Transfer this call to a customer care specialist."
            );
        }
        if (authentication.status() == AuthenticationStatus.OTP_REQUIRED
                || authentication.status() == AuthenticationStatus.BIOMETRIC_REQUIRED) {
            authentication = customerAuthService.requestOtp(authenticationId, intent.name());
            session.updateAuthentication(authentication);
        }
        if (authentication.status() == AuthenticationStatus.OTP_SENT) {
            return ToolCallResult.notExecuted(
                    "A one-time code was sent to " + authentication.maskedOtpDestination()
                            + ". Ask the caller to enter six digits using the secure keypad. "
                            + "Do not ask the caller to say the code aloud."
            );
        }
        return ToolCallResult.notExecuted(
                "Secure authentication is required before this banking action."
        );
    }

    private void emit(String sessionId, RealtimeOutputEvent event) {
        Consumer<RealtimeOutputEvent> sink = outputSinks.get(sessionId);
        if (sink != null) {
            sink.accept(event);
        }
    }

    private final class Listener implements WebSocket.Listener {
        private final String sessionId;
        private final String instructions;
        private final String model;
        private final StringBuilder textBuffer = new StringBuilder();

        private Listener(String sessionId, String instructions, String model) {
            this.sessionId = sessionId;
            this.instructions = instructions;
            this.model = model;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.sendText(write(sessionUpdate(instructions, model)), true);
            WebSocket.Listener.super.onOpen(webSocket);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            textBuffer.append(data);
            if (last) {
                handleEvent(sessionId, textBuffer.toString());
                textBuffer.setLength(0);
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            sockets.remove(sessionId);
            log.info("OpenAI Realtime socket closed session={} code={} reason={}", sessionId, statusCode, reason);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            recordProvider(InstantSample.start(), "socket_error");
            log.error("OpenAI Realtime socket error session={}", sessionId, error);
            emit(sessionId, new RealtimeOutputEvent("error", "OpenAI Realtime socket error"));
        }
    }

    private String write(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize OpenAI Realtime event", ex);
        }
    }

    private void recordProvider(InstantSample sample, String outcome) {
        if (operationalMetrics != null) {
            operationalMetrics.recordAiProvider(sample.elapsed(), outcome);
        }
    }

    private record InstantSample(java.time.Instant startedAt) {
        static InstantSample start() {
            return new InstantSample(java.time.Instant.now());
        }

        Duration elapsed() {
            return Duration.between(startedAt, java.time.Instant.now());
        }
    }
}
