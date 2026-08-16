package com.holos.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

/**
 * The only path by which an {@link AgentVersion} is created. Both factory methods here are the
 * save-time gate the plan calls for: a {@link AgentType#CONVERSATION_FLOW} graph is run through
 * {@link FlowGraphValidator} — and therefore fails, if it is going to fail, before a row is ever
 * written, not the first time a call reaches it.
 */
@Service
public class AgentVersionService {

    private final AgentDefinitionRepository agentDefinitionRepository;
    private final AgentVersionRepository agentVersionRepository;
    private final FlowGraphValidator flowGraphValidator;
    private final ObjectMapper objectMapper;

    public AgentVersionService(
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository,
            FlowGraphValidator flowGraphValidator,
            ObjectMapper objectMapper
    ) {
        this.agentDefinitionRepository = agentDefinitionRepository;
        this.agentVersionRepository = agentVersionRepository;
        this.flowGraphValidator = flowGraphValidator;
        this.objectMapper = objectMapper;
    }

    public AgentDefinition createAgent(String tenantId, String name, String industry) {
        return agentDefinitionRepository.save(new AgentDefinition(tenantId, name, industry));
    }

    /** Validates {@code graph} before writing anything — a malformed graph never reaches the database. */
    public AgentVersion createConversationFlowVersion(AgentDefinition agentDefinition, FlowGraph graph) {
        flowGraphValidator.validate(graph);
        AgentVersion version = new AgentVersion(
                agentDefinition,
                nextVersionNumber(agentDefinition),
                AgentType.CONVERSATION_FLOW,
                null,
                writeJson(graph),
                "[]",
                "[]"
        );
        return agentVersionRepository.save(version);
    }

    public AgentVersion createSinglePromptVersion(AgentDefinition agentDefinition, String promptText) {
        if (promptText == null || promptText.isBlank()) {
            throw new FlowGraphValidationException("A single-prompt agent requires non-blank prompt text.");
        }
        AgentVersion version = new AgentVersion(
                agentDefinition,
                nextVersionNumber(agentDefinition),
                AgentType.SINGLE_PROMPT,
                promptText,
                null,
                "[]",
                "[]"
        );
        return agentVersionRepository.save(version);
    }

    public FlowGraph readGraph(AgentVersion version) {
        if (version.getAgentType() != AgentType.CONVERSATION_FLOW) {
            throw new IllegalStateException(
                    "Version " + version.getVersionId() + " is " + version.getAgentType() + ", not a conversation flow.");
        }
        return readJson(version.getGraphJson(), FlowGraph.class);
    }

    /**
     * Promotion only moves forward (see {@link AgentVersion#promoteTo}); the fields that matter —
     * type, prompt, graph, tool bindings — were already immutable from the moment the version was
     * created, since nothing on {@link AgentVersion} exposes a setter for them.
     */
    public AgentVersion promote(AgentVersion version, AgentVersionStatus target, String promotedBy) {
        version.promoteTo(target, promotedBy);
        return agentVersionRepository.save(version);
    }

    private int nextVersionNumber(AgentDefinition agentDefinition) {
        return agentVersionRepository.findTopByAgentDefinitionOrderByVersionNumberDesc(agentDefinition)
                .map(latest -> latest.getVersionNumber() + 1)
                .orElse(1);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize agent version payload.", exception);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize agent version payload.", exception);
        }
    }
}
