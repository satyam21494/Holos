package com.holos.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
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

    public List<AgentDefinition> listAgents(String tenantId) {
        return agentDefinitionRepository.findByTenantId(tenantId);
    }

    /**
     * Filters by tenant and id together (see {@link AgentDefinitionRepository#findByAgentIdAndTenantId}),
     * so an agent belonging to another tenant 404s exactly like one that was never created.
     */
    public AgentDefinition requireAgent(String tenantId, String agentId) {
        return agentDefinitionRepository.findByAgentIdAndTenantId(agentId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown agent: " + agentId));
    }

    public List<AgentVersion> listVersions(AgentDefinition agentDefinition) {
        return agentVersionRepository.findByAgentDefinitionOrderByVersionNumberDesc(agentDefinition);
    }

    /**
     * Scoped to the given {@code agentDefinition} (already tenant-checked by the caller via
     * {@link #requireAgent}) rather than a bare {@code findByVersionId} — a version id that belongs
     * to a different agent must 404 here exactly like one that doesn't exist, not leak that it
     * exists under some other agent.
     */
    public AgentVersion requireVersion(AgentDefinition agentDefinition, String versionId) {
        return agentVersionRepository.findByVersionId(versionId)
                .filter(version -> version.getAgentDefinition().getId().equals(agentDefinition.getId()))
                .orElseThrow(() -> new EntityNotFoundException("Unknown agent version: " + versionId));
    }

    /** Validates {@code graph} before writing anything — a malformed graph never reaches the database. */
    public AgentVersion createConversationFlowVersion(AgentDefinition agentDefinition, FlowGraph graph) {
        return createConversationFlowVersion(agentDefinition, graph, AgentVoiceConfig.UNSET);
    }

    /** As above, additionally authoring the voice/language/model this version speaks with — see
     * {@link AgentVoiceConfig}. {@code voiceConfig} has already validated its own shape by the time
     * it reaches here (a record's compact constructor runs at construction, not at this call), so
     * there is nothing left to check before writing. */
    public AgentVersion createConversationFlowVersion(
            AgentDefinition agentDefinition, FlowGraph graph, AgentVoiceConfig voiceConfig
    ) {
        flowGraphValidator.validate(graph);
        AgentVersion version = new AgentVersion(
                agentDefinition,
                nextVersionNumber(agentDefinition),
                AgentType.CONVERSATION_FLOW,
                null,
                writeJson(graph),
                "[]",
                "[]",
                voiceConfig
        );
        return agentVersionRepository.save(version);
    }

    public AgentVersion createSinglePromptVersion(AgentDefinition agentDefinition, String promptText) {
        return createSinglePromptVersion(agentDefinition, promptText, AgentVoiceConfig.UNSET);
    }

    public AgentVersion createSinglePromptVersion(
            AgentDefinition agentDefinition, String promptText, AgentVoiceConfig voiceConfig
    ) {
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
                "[]",
                voiceConfig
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

    /** Configures {@code version}'s share of A/B traffic — see {@link AgentVersionTrafficRouter}.
     * Only meaningful once the version is {@link AgentVersionStatus#PRODUCTION} (an unpromoted
     * version is never eligible to serve a call at all, split or not), so this refuses to set one
     * on anything else rather than silently accepting a value that can never take effect.
     * {@code percentage} of {@code null} clears an explicit share back to "split the remainder
     * evenly," the router's own default. */
    public AgentVersion setTrafficPercentage(AgentVersion version, Integer percentage) {
        if (version.getStatus() != AgentVersionStatus.PRODUCTION) {
            throw new IllegalArgumentException(
                    "Traffic percentage only applies to a PRODUCTION version; " + version.getVersionId()
                            + " is " + version.getStatus() + ".");
        }
        if (percentage != null && (percentage < 0 || percentage > 100)) {
            throw new IllegalArgumentException("Traffic percentage must be between 0 and 100, got: " + percentage);
        }
        version.setTrafficPercentage(percentage);
        return agentVersionRepository.save(version);
    }

    /** Idempotent by nature ({@link AgentDefinition#markTested} only ever sets the flag true), but
     * still guarded here rather than writing unconditionally — a builder opening the test panel
     * again on an agent already marked tested is the common case after the first time, and there is
     * no reason to issue a write for it. */
    public void markTested(AgentDefinition agentDefinition) {
        if (!agentDefinition.isHasBeenTested()) {
            agentDefinition.markTested();
            agentDefinitionRepository.save(agentDefinition);
        }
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
