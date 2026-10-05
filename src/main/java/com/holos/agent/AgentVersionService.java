package com.holos.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tools.RegisteredTool;
import com.holos.tools.ToolRegistry;
import com.holos.tools.custom.CustomToolDefinitionService;
import jakarta.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final ToolRegistry toolRegistry;
    private final CustomToolDefinitionService customToolDefinitionService;
    private final AgentVersionReviewService reviewService;
    private final AgentVersionEventRepository eventRepository;

    public AgentVersionService(
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository,
            FlowGraphValidator flowGraphValidator,
            ObjectMapper objectMapper,
            ToolRegistry toolRegistry,
            CustomToolDefinitionService customToolDefinitionService,
            AgentVersionReviewService reviewService,
            AgentVersionEventRepository eventRepository
    ) {
        this.agentDefinitionRepository = agentDefinitionRepository;
        this.agentVersionRepository = agentVersionRepository;
        this.flowGraphValidator = flowGraphValidator;
        this.objectMapper = objectMapper;
        this.toolRegistry = toolRegistry;
        this.customToolDefinitionService = customToolDefinitionService;
        this.reviewService = reviewService;
        this.eventRepository = eventRepository;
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
        return createConversationFlowVersion(agentDefinition, graph, voiceConfig, AgentBehaviorConfig.UNSET, null);
    }

    /** Full-fidelity creation, all four authored-content facets a version can carry at once. */
    public AgentVersion createConversationFlowVersion(
            AgentDefinition agentDefinition,
            FlowGraph graph,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables
    ) {
        return createConversationFlowVersion(
                agentDefinition, graph, voiceConfig, behaviorConfig, dynamicVariables, List.of());
    }

    /** Full-fidelity creation including the explicit tool allowlist used by this agent version. */
    public AgentVersion createConversationFlowVersion(
            AgentDefinition agentDefinition,
            FlowGraph graph,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables,
            List<String> toolBindings
    ) {
        flowGraphValidator.validate(graph, agentDefinition.getTenantId());
        List<String> normalizedToolBindings = validateToolBindings(agentDefinition, toolBindings);
        AgentVersion version = new AgentVersion(
                agentDefinition,
                nextVersionNumber(agentDefinition),
                AgentType.CONVERSATION_FLOW,
                null,
                writeJson(graph),
                writeJson(normalizedToolBindings),
                "[]",
                voiceConfig,
                behaviorConfig,
                writeJsonOrNull(dynamicVariables)
        );
        return agentVersionRepository.save(version);
    }

    public AgentVersion createSinglePromptVersion(AgentDefinition agentDefinition, String promptText) {
        return createSinglePromptVersion(agentDefinition, promptText, AgentVoiceConfig.UNSET);
    }

    public AgentVersion createSinglePromptVersion(
            AgentDefinition agentDefinition, String promptText, AgentVoiceConfig voiceConfig
    ) {
        return createSinglePromptVersion(
                agentDefinition, promptText, voiceConfig, AgentBehaviorConfig.UNSET, null);
    }

    /** Full-fidelity creation, all four authored-content facets a version can carry at once. */
    public AgentVersion createSinglePromptVersion(
            AgentDefinition agentDefinition,
            String promptText,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables
    ) {
        return createSinglePromptVersion(
                agentDefinition, promptText, voiceConfig, behaviorConfig, dynamicVariables, List.of());
    }

    /** Full-fidelity creation including the explicit tool allowlist used by this agent version. */
    public AgentVersion createSinglePromptVersion(
            AgentDefinition agentDefinition,
            String promptText,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables,
            List<String> toolBindings
    ) {
        if (promptText == null || promptText.isBlank()) {
            throw new FlowGraphValidationException("A single-prompt agent requires non-blank prompt text.");
        }
        List<String> normalizedToolBindings = validateToolBindings(agentDefinition, toolBindings);
        AgentVersion version = new AgentVersion(
                agentDefinition,
                nextVersionNumber(agentDefinition),
                AgentType.SINGLE_PROMPT,
                promptText,
                null,
                writeJson(normalizedToolBindings),
                "[]",
                voiceConfig,
                behaviorConfig,
                writeJsonOrNull(dynamicVariables)
        );
        return agentVersionRepository.save(version);
    }

    /**
     * Overwrites a DRAFT's own content in place instead of minting a new version — what makes
     * autosave possible without flooding the version list with a new row on every debounced save.
     * {@code status != DRAFT} is refused outright: a builder who wants to change a promoted
     * version's behavior has to author a new draft from it, the same as they always have, because
     * {@link AgentVersionStatus#STAGING}/{@link AgentVersionStatus#PRODUCTION}/{@link
     * AgentVersionStatus#ARCHIVED} being exactly what they were when promoted is the entire audit
     * guarantee this class's own header javadoc has always promised.
     *
     * <p>{@code promptText}/{@code graph} must match the version's own {@code agentType} — the type
     * itself is not editable, matching {@link AgentVersion#applyDraftUpdate}'s own contract.
     */
    public AgentVersion updateDraft(
            AgentVersion version,
            String promptText,
            FlowGraph graph,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables
    ) {
        return updateDraft(version, promptText, graph, voiceConfig, behaviorConfig, dynamicVariables, List.of());
    }

    /** Full-replace draft update used by the editor's debounced autosave, without a revision check. */
    public AgentVersion updateDraft(
            AgentVersion version,
            String promptText,
            FlowGraph graph,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables,
            List<String> toolBindings
    ) {
        return updateDraft(version, promptText, graph, voiceConfig, behaviorConfig, dynamicVariables, toolBindings, null);
    }

    /**
     * As above, but when {@code expectedRevision} is given the save only proceeds if the row is still
     * at that revision. That is what turns "two windows editing one draft" from a silent
     * last-writer-wins overwrite into a conflict the second writer is told about. {@code null} keeps
     * the old unchecked behaviour for API clients that do not track revisions.
     */
    public AgentVersion updateDraft(
            AgentVersion version,
            String promptText,
            FlowGraph graph,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            Map<String, String> dynamicVariables,
            List<String> toolBindings,
            Long expectedRevision
    ) {
        if (expectedRevision != null && expectedRevision != version.getRevision()) {
            throw new AgentVersionRevisionConflictException(version.getVersionId(), expectedRevision, version.getRevision());
        }
        if (version.getStatus() != AgentVersionStatus.DRAFT) {
            throw new IllegalArgumentException(
                    "Only a DRAFT version can be updated in place; " + version.getVersionId()
                            + " is " + version.getStatus() + ". Create a new draft instead.");
        }

        List<String> normalizedToolBindings = validateToolBindings(version.getAgentDefinition(), toolBindings);
        String graphJson;
        if (version.getAgentType() == AgentType.CONVERSATION_FLOW) {
            if (graph == null) {
                throw new IllegalArgumentException("graph is required for a CONVERSATION_FLOW version.");
            }
            flowGraphValidator.validate(graph, version.getAgentDefinition().getTenantId());
            graphJson = writeJson(graph);
        } else {
            if (promptText == null || promptText.isBlank()) {
                throw new FlowGraphValidationException("A single-prompt agent requires non-blank prompt text.");
            }
            graphJson = null;
        }

        version.applyDraftUpdate(
                version.getAgentType() == AgentType.CONVERSATION_FLOW ? null : promptText,
                graphJson,
                voiceConfig,
                behaviorConfig,
                writeJsonOrNull(dynamicVariables),
                writeJson(normalizedToolBindings)
        );
        return agentVersionRepository.save(version);
    }

    /** Never null — an unset field on the version means {@link Map#of()}, not a client-visible
     * distinction between "no variables" and "variables never configured." */
    public Map<String, String> readDynamicVariables(AgentVersion version) {
        if (version.getDefaultDynamicVariablesJson() == null) {
            return Map.of();
        }
        return readJson(version.getDefaultDynamicVariablesJson(), new TypeReference<Map<String, String>>() { });
    }

    /** Never null — the version row always contains a JSON array, even when no tools are selected. */
    public List<String> readToolBindings(AgentVersion version) {
        if (version.getToolBindingsJson() == null || version.getToolBindingsJson().isBlank()) {
            return List.of();
        }
        return List.copyOf(readJson(version.getToolBindingsJson(), new TypeReference<List<String>>() { }));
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
    @Transactional
    public AgentVersion promote(AgentVersion version, AgentVersionStatus target, String promotedBy) {
        if (target == AgentVersionStatus.PRODUCTION) {
            validateProductionContent(version);
            // Server-side gate: a no-op unless agent.versioning.review.required is on.
            reviewService.requireApprovalForProduction(version, promotedBy);
        }
        AgentVersionStatus from = version.getStatus();
        version.promoteTo(target, promotedBy);
        AgentVersion saved = agentVersionRepository.save(version);
        recordEvent(saved, AgentVersionEventType.PROMOTED, from, target, promotedBy, null);
        return saved;
    }

    /** What a rollback changed, so the caller can show exactly that and nothing it did not do. */
    public record RollbackResult(AgentVersion restored, List<AgentVersion> retired) {
    }

    /**
     * Puts {@code target} back in service as the only PRODUCTION version and archives whatever was
     * live. This changes real routing: {@code BankingVoiceAgentService} resolves calls to the
     * agent's PRODUCTION versions, so the next call after this commits runs the restored content.
     *
     * <p>Only a version the release history shows actually served as PRODUCTION can be restored,
     * and its content is re-validated like any publish. A review is deliberately not required: the
     * content was already live, and a rollback that waits on a reviewer is not a rollback. The
     * reason is mandatory and stored with the event.
     */
    @Transactional
    public RollbackResult rollback(AgentDefinition agent, String targetVersionId, String actor, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A rollback needs a reason; it is recorded in the release history.");
        }
        String cleanReason = reason.strip();
        if (cleanReason.length() > 500) {
            throw new IllegalArgumentException("reason must be at most 500 characters.");
        }
        AgentVersion target = requireVersion(agent, targetVersionId);
        if (target.getStatus() != AgentVersionStatus.ARCHIVED && target.getStatus() != AgentVersionStatus.PRODUCTION) {
            throw new IllegalArgumentException(
                    "Only a version that has been live can be rolled back to; " + targetVersionId + " is "
                            + target.getStatus() + ".");
        }
        boolean wasLive = !eventRepository.findByTenantIdAndVersionIdAndToStatus(
                agent.getTenantId(), target.getVersionId(), AgentVersionStatus.PRODUCTION).isEmpty();
        if (!wasLive) {
            throw new IllegalArgumentException(
                    "There is no record that " + targetVersionId + " ever served as PRODUCTION, so it cannot be rolled back to.");
        }
        List<AgentVersion> live = agentVersionRepository
                .findByAgentDefinitionAndStatus(agent, AgentVersionStatus.PRODUCTION);
        List<AgentVersion> toRetire = live.stream().filter(version -> !version.getVersionId().equals(target.getVersionId())).toList();
        if (target.getStatus() == AgentVersionStatus.PRODUCTION && toRetire.isEmpty()) {
            throw new IllegalArgumentException(targetVersionId + " is already the only live version; there is nothing to roll back.");
        }
        validateProductionContent(target);

        for (AgentVersion version : toRetire) {
            version.promoteTo(AgentVersionStatus.ARCHIVED, actor);
            agentVersionRepository.save(version);
            recordEvent(version, AgentVersionEventType.ROLLED_OFF, AgentVersionStatus.PRODUCTION,
                    AgentVersionStatus.ARCHIVED, actor, "Replaced by rollback to " + target.getVersionId() + ": " + cleanReason);
        }
        AgentVersionStatus from = target.getStatus();
        if (from == AgentVersionStatus.ARCHIVED) {
            target.restoreToProduction(actor);
        } else {
            target.setTrafficPercentage(null);
        }
        AgentVersion restored = agentVersionRepository.save(target);
        recordEvent(restored, AgentVersionEventType.ROLLED_BACK_TO, from, AgentVersionStatus.PRODUCTION, actor, cleanReason);
        return new RollbackResult(restored, toRetire);
    }

    /** Release events for an agent, newest first, capped at {@code limit}. */
    @Transactional(readOnly = true)
    public List<AgentVersionEvent> releaseHistory(AgentDefinition agent, int limit) {
        return eventRepository.findByTenantIdAndAgentIdOrderByCreatedAtDescIdDesc(
                agent.getTenantId(), agent.getAgentId(), org.springframework.data.domain.PageRequest.of(0, Math.max(1, Math.min(limit, 200))));
    }

    /** Versions a rollback may restore: not live now, but recorded as having been live. */
    @Transactional(readOnly = true)
    public List<AgentVersion> rollbackTargets(AgentDefinition agent) {
        return listVersions(agent).stream()
                .filter(version -> version.getStatus() == AgentVersionStatus.ARCHIVED)
                .filter(version -> !eventRepository.findByTenantIdAndVersionIdAndToStatus(
                        agent.getTenantId(), version.getVersionId(), AgentVersionStatus.PRODUCTION).isEmpty())
                .toList();
    }

    private void recordEvent(
            AgentVersion version, AgentVersionEventType type, AgentVersionStatus from, AgentVersionStatus to,
            String actor, String note
    ) {
        AgentDefinition agent = version.getAgentDefinition();
        eventRepository.save(new AgentVersionEvent(
                agent.getTenantId(), agent.getAgentId(), version.getVersionId(), type, from, to, actor, note));
    }

    /** Explicit publish vocabulary for the builder; promotion remains available for staging and
     * backwards-compatible API clients. */
    public AgentVersion publish(AgentVersion version, String promotedBy) {
        return promote(version, AgentVersionStatus.PRODUCTION, promotedBy);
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

    /**
     * Normalizes a requested tool allowlist through the same tenant and industry checks used when a
     * version is written. Vibe Studio calls this before a proposal is persisted, so a generated
     * review card cannot advertise a tool the later apply step would reject.
     */
    public List<String> validateToolBindings(AgentDefinition agentDefinition, List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            return List.of();
        }
        IndustryType industry = IndustryType.from(agentDefinition.getIndustry());
        Set<String> uniqueNames = new LinkedHashSet<>();
        for (String name : requested) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Tool bindings cannot contain a blank tool name.");
            }
            uniqueNames.add(name.trim());
        }

        List<String> validNames = new ArrayList<>();
        for (String name : uniqueNames) {
            RegisteredTool tool = toolRegistry.find(name)
                    .orElseGet(() -> customToolDefinitionService.findEnabled(agentDefinition.getTenantId(), name)
                            .map(definition -> definition.toRegisteredTool())
                            .orElse(null));
            if (tool == null) {
                throw new IllegalArgumentException("Tool is not available to this tenant: " + name);
            }
            if (!tool.availableTo(industry)) {
                throw new IllegalArgumentException(
                        "Tool " + name + " is not available for industry " + agentDefinition.getIndustry() + ".");
            }
            validNames.add(name);
        }
        return List.copyOf(validNames);
    }

    private void validateProductionContent(AgentVersion version) {
        FlowGraph graph = version.getAgentType() == AgentType.CONVERSATION_FLOW
                && version.getGraphJson() != null && !version.getGraphJson().isBlank()
                ? readGraph(version) : null;
        if (graph != null && graph.nodes().stream().anyMatch(node ->
                node.workflowKey() != null && node.workflowKey().startsWith("example_claim_"))) {
            throw new IllegalArgumentException("Sandbox example workflows cannot be published to production. Replace them with configured live workflows first.");
        }
        if (version.getAgentType() == AgentType.SINGLE_PROMPT
                && (version.getPromptText() == null || version.getPromptText().isBlank())) {
            throw new IllegalArgumentException("Cannot publish a single-prompt agent without prompt text.");
        }
        if (version.getAgentType() == AgentType.CONVERSATION_FLOW
                && (version.getGraphJson() == null || version.getGraphJson().isBlank())) {
            throw new IllegalArgumentException("Cannot publish a conversation flow without a graph.");
        }
    }

    /** {@code null}/empty stays {@code null} rather than becoming the literal string {@code "{}"} —
     * lets {@link AgentVersion#getDefaultDynamicVariablesJson} distinguish "never configured" from
     * "explicitly configured to be empty," which {@link #readDynamicVariables} then normalizes back
     * to {@link Map#of()} either way for its own caller. */
    private String writeJsonOrNull(Map<String, String> value) {
        return value == null || value.isEmpty() ? null : writeJson(value);
    }

    private <T> T readJson(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize agent version payload.", exception);
        }
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize agent version payload.", exception);
        }
    }
}
