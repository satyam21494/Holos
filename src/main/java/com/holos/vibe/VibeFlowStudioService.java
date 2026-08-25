package com.holos.vibe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentBehaviorConfig;
import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionResponse;
import com.holos.agent.AgentVersionService;
import com.holos.agent.AgentVoiceConfig;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowGraphValidator;
import com.holos.agent.FlowNode;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.industry.IndustryType;
import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowPhase;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The one write boundary for Vibe Agent Studio. A provider recommends a registered workflow, then
 * this service creates the graph, validates it, persists the review record, and only creates a new
 * DRAFT after an author explicitly applies the proposal.
 */
@Service
@EnableConfigurationProperties(VibeStudioProperties.class)
public class VibeFlowStudioService {

    private final AgentVersionService agentVersionService;
    private final LifecycleWorkflowRegistry workflowRegistry;
    private final FlowGraphValidator flowGraphValidator;
    private final VibeFlowGenerationRepository generations;
    private final VibeFlowGenerator generator;
    private final VibeStudioProperties properties;
    private final ObjectMapper objectMapper;
    private final EventPublisher events;
    private final TransactionTemplate transactions;

    public VibeFlowStudioService(
            AgentVersionService agentVersionService,
            LifecycleWorkflowRegistry workflowRegistry,
            FlowGraphValidator flowGraphValidator,
            VibeFlowGenerationRepository generations,
            VibeFlowGenerator generator,
            VibeStudioProperties properties,
            ObjectMapper objectMapper,
            EventPublisher events,
            TransactionTemplate transactions
    ) {
        this.agentVersionService = agentVersionService;
        this.workflowRegistry = workflowRegistry;
        this.flowGraphValidator = flowGraphValidator;
        this.generations = generations;
        this.generator = generator;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.events = events;
        this.transactions = transactions;
    }

    public VibeFlowGenerationResponse generate(String tenantId, String agentId, VibeFlowGenerateRequest request) {
        validateRequestLimits(request);
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        IndustryType industry = IndustryType.from(agent.getIndustry());
        AgentVersion baseVersion = requireBaseVersion(agent, request.baseVersionId());
        List<String> toolBindings = agentVersionService.validateToolBindings(agent, request.toolBindings());
        List<VibeWorkflowCapability> capabilities = workflowRegistry.reachableBy(industry).stream()
                .map(workflow -> new VibeWorkflowCapability(
                        workflow.workflowKey(), workflow.requiredSlots(), workflow.requiredAuthLevel(), workflow.requiresConfirmation()))
                .toList();
        if (capabilities.isEmpty()) {
            throw new VibeFlowGenerationUnavailableException(
                    "No callable workflows are registered for " + industry.displayName() + ".");
        }

        VibeFlowDecision decision = generator.generate(new VibeFlowGenerationInput(
                request.objective().strip(), blankToNull(request.context()), industry, capabilities, toolBindings));
        LifecycleWorkflow workflow = workflowRegistry.find(decision.workflowKey())
                .filter(candidate -> candidate.industry() == industry)
                .orElseThrow(() -> new VibeFlowGenerationUnavailableException(
                        "Vibe Studio selected a workflow outside this agent's industry."));
        FlowGraph graph = graphFor(workflow);
        flowGraphValidator.validate(graph, tenantId);

        return transactions.execute(status -> {
            VibeFlowGeneration saved = generations.save(new VibeFlowGeneration(
                    tenantId,
                    agentId,
                    baseVersion == null ? null : baseVersion.getVersionId(),
                    request.objective().strip(),
                    blankToNull(request.context()),
                    safeTitle(decision.title(), workflow),
                    safeSummary(decision.summary(), workflow),
                    write(graph),
                    write(toolBindings),
                    write(safetyNotes(decision, workflow, toolBindings)),
                    generator.providerName(),
                    blankToNull(request.requestedBy())
            ));
            events.publish(DomainEvent.forTenant(
                    "VibeFlowGenerated", saved.getGenerationId(), tenantId,
                    Map.of("agentId", agentId, "workflowKey", workflow.workflowKey(), "provider", generator.providerName(),
                            "toolCount", String.valueOf(toolBindings.size()))));
            return response(saved);
        });
    }

    public List<VibeFlowGenerationResponse> list(String tenantId, String agentId) {
        agentVersionService.requireAgent(tenantId, agentId);
        return generations.findTop50ByTenantIdAndAgentIdOrderByCreatedAtDesc(tenantId, agentId).stream()
                .map(this::response)
                .toList();
    }

    public VibeFlowGenerationResponse get(String tenantId, String agentId, String generationId) {
        agentVersionService.requireAgent(tenantId, agentId);
        return response(requireGeneration(tenantId, agentId, generationId));
    }

    @Transactional
    public VibeFlowApplyResponse apply(
            String tenantId, String agentId, String generationId, VibeFlowApplyRequest request
    ) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        VibeFlowGeneration generation = requireGenerationForUpdate(tenantId, agentId, generationId);
        if (generation.getStatus() == VibeGenerationStatus.APPLIED) {
            AgentVersion existing = agentVersionService.requireVersion(agent, generation.getAppliedVersionId());
            return new VibeFlowApplyResponse(response(generation), versionResponse(existing));
        }
        if (generation.getStatus() != VibeGenerationStatus.VALIDATED) {
            throw new VibeFlowGenerationStateException("Only a validated Vibe proposal can be applied.");
        }
        FlowGraph graph = read(generation.getGraphJson(), FlowGraph.class);
        // Revalidate at the moment a proposal becomes a version. Registry/tool availability may have
        // changed between generation and review; a stale proposal must fail closed.
        flowGraphValidator.validate(graph, tenantId);
        List<String> toolBindings = read(generation.getToolBindingsJson(), new TypeReference<List<String>>() { });
        AgentVersion baseVersion = requireBaseVersion(agent, generation.getBaseVersionId());
        AgentVoiceConfig voice = baseVersion == null ? AgentVoiceConfig.UNSET : baseVersion.getVoiceConfig();
        AgentBehaviorConfig behavior = baseVersion == null ? AgentBehaviorConfig.UNSET : baseVersion.getBehaviorConfig();
        Map<String, String> variables = baseVersion == null ? Map.of() : agentVersionService.readDynamicVariables(baseVersion);
        AgentVersion version = agentVersionService.createConversationFlowVersion(
                agent, graph, voice, behavior, variables, toolBindings);
        generation.apply(actor(request.appliedBy()), version.getVersionId());
        generations.save(generation);
        events.publish(DomainEvent.forTenant(
                "VibeFlowApplied", generation.getGenerationId(), tenantId,
                Map.of("agentId", agentId, "versionId", version.getVersionId(), "appliedBy", actor(request.appliedBy()))));
        return new VibeFlowApplyResponse(response(generation), versionResponse(version));
    }

    @Transactional
    public VibeFlowGenerationResponse reject(
            String tenantId, String agentId, String generationId, VibeFlowRejectRequest request
    ) {
        agentVersionService.requireAgent(tenantId, agentId);
        VibeFlowGeneration generation = requireGenerationForUpdate(tenantId, agentId, generationId);
        generation.reject(actor(request.rejectedBy()), blankToNull(request.reason()));
        generations.save(generation);
        events.publish(DomainEvent.forTenant(
                "VibeFlowRejected", generation.getGenerationId(), tenantId,
                Map.of("agentId", agentId, "rejectedBy", actor(request.rejectedBy()))));
        return response(generation);
    }

    private AgentVersion requireBaseVersion(AgentDefinition agent, String versionId) {
        return versionId == null || versionId.isBlank() ? null : agentVersionService.requireVersion(agent, versionId);
    }

    private void validateRequestLimits(VibeFlowGenerateRequest request) {
        if (request.objective().length() > properties.getMaxObjectiveCharacters()) {
            throw new IllegalArgumentException(
                    "objective exceeds the configured Vibe Studio limit of "
                            + properties.getMaxObjectiveCharacters() + " characters.");
        }
        if (request.context() != null && request.context().length() > properties.getMaxContextCharacters()) {
            throw new IllegalArgumentException(
                    "context exceeds the configured Vibe Studio limit of "
                            + properties.getMaxContextCharacters() + " characters.");
        }
    }

    private VibeFlowGeneration requireGeneration(String tenantId, String agentId, String generationId) {
        return generations.findByGenerationIdAndTenantIdAndAgentId(generationId, tenantId, agentId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown Vibe flow generation: " + generationId));
    }

    private VibeFlowGeneration requireGenerationForUpdate(String tenantId, String agentId, String generationId) {
        return generations.findForUpdate(generationId, tenantId, agentId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown Vibe flow generation: " + generationId));
    }

    private FlowGraph graphFor(LifecycleWorkflow workflow) {
        // A LifecycleWorkflow already owns the full governed lifecycle (auth, validation, action,
        // result, handoff). One node is therefore the only semantic graph shape to create without
        // fabricating intermediate actions that the runtime does not own.
        String nodeId = "flow-" + workflow.workflowKey().replaceAll("[^a-zA-Z0-9_-]", "-");
        return new FlowGraph(List.of(new FlowNode(nodeId, WorkflowPhase.INTAKE, workflow.workflowKey(), null, 160d, 140d)), List.of());
    }

    private List<String> safetyNotes(VibeFlowDecision decision, LifecycleWorkflow workflow, List<String> toolBindings) {
        List<String> notes = new java.util.ArrayList<>();
        if (decision.safetyNotes() != null) {
            decision.safetyNotes().stream().filter(note -> note != null && !note.isBlank()).limit(4)
                    .map(note -> limit(note.strip(), 240)).forEach(notes::add);
        }
        notes.add("The " + workflow.workflowKey() + " workflow remains the authority for required slots and verification.");
        if (toolBindings.isEmpty()) {
            notes.add("No tools are bound until an author selects them.");
        }
        notes.add("This proposal is only a DRAFT until a separate promotion and publish action.");
        return notes.stream().distinct().limit(6).toList();
    }

    private String safeTitle(String title, LifecycleWorkflow workflow) {
        return title == null || title.isBlank()
                ? workflow.workflowKey().replace('_', ' ') + " flow"
                : limit(title.strip(), 120);
    }

    private String safeSummary(String summary, LifecycleWorkflow workflow) {
        return summary == null || summary.isBlank()
                ? "Uses the registered " + workflow.workflowKey() + " workflow."
                : limit(summary.strip(), 1000);
    }

    private String actor(String actor) {
        return actor == null || actor.isBlank() ? "vibe-studio" : limit(actor.strip(), 120);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String limit(String value, int maximum) {
        return value.length() <= maximum ? value : value.substring(0, maximum).strip();
    }

    private VibeFlowGenerationResponse response(VibeFlowGeneration generation) {
        return new VibeFlowGenerationResponse(
                generation.getGenerationId(), generation.getAgentId(), generation.getBaseVersionId(),
                generation.getObjective(), generation.getContext(), generation.getTitle(), generation.getSummary(),
                read(generation.getGraphJson(), FlowGraph.class),
                read(generation.getToolBindingsJson(), new TypeReference<List<String>>() { }),
                read(generation.getSafetyNotesJson(), new TypeReference<List<String>>() { }),
                generation.getProvider(), generation.getStatus(), generation.getCreatedBy(), generation.getCreatedAt(),
                generation.getAppliedBy(), generation.getAppliedVersionId(), generation.getAppliedAt(),
                generation.getRejectedBy(), generation.getRejectionReason(), generation.getRejectedAt());
    }

    private AgentVersionResponse versionResponse(AgentVersion version) {
        return AgentVersionResponse.from(
                version,
                agentVersionService.readGraph(version),
                agentVersionService.readDynamicVariables(version),
                agentVersionService.readToolBindings(version));
    }

    private String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize Vibe flow generation.", exception);
        }
    }

    private <T> T read(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to read Vibe flow generation.", exception);
        }
    }

    private <T> T read(String json, TypeReference<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to read Vibe flow generation.", exception);
        }
    }
}
