package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.workflow.WorkflowPhase;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercises the real persistence path — Flyway migration, JPA mapping, the unique constraints — not
 * just the in-memory logic, since a schema/entity mismatch is exactly the kind of thing an in-memory
 * fake repository would never catch.
 */
@SpringBootTest
@Transactional
class AgentVersionServiceTest {

    private static final String TENANT = "torrent-power";

    @Autowired
    private AgentVersionService agentVersionService;

    @Autowired
    private AgentDefinitionRepository agentDefinitionRepository;

    @Autowired
    private AgentVersionRepository agentVersionRepository;

    @Test
    void createsAnAgentAndFindsItByItsPublicId() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");

        assertThat(agent.getId()).isNotNull();
        assertThat(agent.getAgentId()).startsWith("agt_");
        assertThat(agentDefinitionRepository.findByAgentId(agent.getAgentId())).isPresent();
    }

    @Test
    void aValidConversationFlowVersionIsPersistedAsDraftAtVersionOne() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        FlowGraph graph = simpleValidGraph();

        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, graph);

        assertThat(version.getVersionId()).startsWith("ver_");
        assertThat(version.getVersionNumber()).isEqualTo(1);
        assertThat(version.getStatus()).isEqualTo(AgentVersionStatus.DRAFT);
        assertThat(version.getAgentType()).isEqualTo(AgentType.CONVERSATION_FLOW);
        assertThat(agentVersionRepository.findByVersionId(version.getVersionId())).isPresent();
    }

    @Test
    void anInvalidGraphIsRejectedBeforeAnythingIsWritten() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        FlowGraph backwardGraph = new FlowGraph(
                List.of(
                        new FlowNode("act", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("intake", WorkflowPhase.INTAKE, "meter_reading_submission")
                ),
                List.of(new FlowEdge("act", "intake"))
        );

        assertThatThrownBy(() -> agentVersionService.createConversationFlowVersion(agent, backwardGraph))
                .isInstanceOf(FlowGraphValidationException.class);

        assertThat(agentVersionRepository.findByAgentDefinitionOrderByVersionNumberDesc(agent)).isEmpty();
    }

    @Test
    void successiveVersionsOfTheSameAgentIncrementTheVersionNumber() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");

        AgentVersion v1 = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());
        AgentVersion v2 = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());

        assertThat(v1.getVersionNumber()).isEqualTo(1);
        assertThat(v2.getVersionNumber()).isEqualTo(2);
    }

    @Test
    void aSinglePromptVersionRequiresNonBlankPromptText() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");

        assertThatThrownBy(() -> agentVersionService.createSinglePromptVersion(agent, "  "))
                .isInstanceOf(FlowGraphValidationException.class);

        AgentVersion version = agentVersionService.createSinglePromptVersion(agent, "You are a helpful assistant.");
        assertThat(version.getAgentType()).isEqualTo(AgentType.SINGLE_PROMPT);
        assertThat(version.getPromptText()).isEqualTo("You are a helpful assistant.");
    }

    @Test
    void toolBindingsAreDeduplicatedPersistedAndIndustryScoped() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Banking agent", "financial-services");

        AgentVersion version = agentVersionService.createSinglePromptVersion(
                agent,
                "You are a secure banking assistant.",
                AgentVoiceConfig.UNSET,
                AgentBehaviorConfig.UNSET,
                null,
                List.of("balance_inquiry", "block_card", "balance_inquiry"));

        assertThat(agentVersionService.readToolBindings(version))
                .containsExactly("balance_inquiry", "block_card");
        AgentVersion reloaded = agentVersionRepository.findByVersionId(version.getVersionId()).orElseThrow();
        assertThat(agentVersionService.readToolBindings(reloaded))
                .containsExactly("balance_inquiry", "block_card");

        assertThatThrownBy(() -> agentVersionService.createSinglePromptVersion(
                agent, "No card action here.", AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET,
                null, List.of("unknown_tool")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not available to this tenant");
    }

    @Test
    void publishingACompleteDraftMovesItDirectlyToProduction() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Banking agent", "financial-services");
        AgentVersion draft = agentVersionService.createSinglePromptVersion(agent, "You are a secure banking assistant.");

        AgentVersion published = agentVersionService.publish(draft, "ops@holos");

        assertThat(published.getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
        assertThat(published.getPromotedBy()).isEqualTo("ops@holos");
        assertThat(published.getPromotedAt()).isNotNull();
    }

    @Test
    void readingTheGraphOfASinglePromptVersionFails() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createSinglePromptVersion(agent, "You are a helpful assistant.");

        assertThatThrownBy(() -> agentVersionService.readGraph(version)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aRoundTrippedGraphMatchesWhatWasSaved() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        FlowGraph original = simpleValidGraph();

        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, original);
        FlowGraph roundTripped = agentVersionService.readGraph(version);

        assertThat(roundTripped).isEqualTo(original);
    }

    @Test
    void promotionMovesForwardThroughDraftStagingProduction() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());

        AgentVersion staged = agentVersionService.promote(version, AgentVersionStatus.STAGING, "ops@holos");
        assertThat(staged.getStatus()).isEqualTo(AgentVersionStatus.STAGING);
        assertThat(staged.getPromotedBy()).isEqualTo("ops@holos");
        assertThat(staged.getPromotedAt()).isNotNull();

        AgentVersion promoted = agentVersionService.promote(staged, AgentVersionStatus.PRODUCTION, "ops@holos");
        assertThat(promoted.getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
    }

    @Test
    void promotionCannotMoveBackward() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());
        AgentVersion promoted = agentVersionService.promote(version, AgentVersionStatus.PRODUCTION, "ops@holos");

        assertThatThrownBy(() -> agentVersionService.promote(promoted, AgentVersionStatus.STAGING, "ops@holos"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void anArchivedVersionCannotBePromotedAtAll() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());
        AgentVersion archived = agentVersionService.promote(version, AgentVersionStatus.ARCHIVED, "ops@holos");

        assertThatThrownBy(() -> agentVersionService.promote(archived, AgentVersionStatus.PRODUCTION, "ops@holos"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void trafficPercentageCanOnlyBeSetOnAProductionVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());

        assertThatThrownBy(() -> agentVersionService.setTrafficPercentage(draft, 50))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void trafficPercentageMustBeWithinZeroToOneHundred() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.promote(
                agentVersionService.createConversationFlowVersion(agent, simpleValidGraph()),
                AgentVersionStatus.PRODUCTION, "ops@holos");

        assertThatThrownBy(() -> agentVersionService.setTrafficPercentage(version, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> agentVersionService.setTrafficPercentage(version, 101))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void trafficPercentageIsSettableAndClearableOnAProductionVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.promote(
                agentVersionService.createConversationFlowVersion(agent, simpleValidGraph()),
                AgentVersionStatus.PRODUCTION, "ops@holos");

        AgentVersion updated = agentVersionService.setTrafficPercentage(version, 30);
        assertThat(updated.getTrafficPercentage()).isEqualTo(30);

        AgentVersion cleared = agentVersionService.setTrafficPercentage(updated, null);
        assertThat(cleared.getTrafficPercentage()).isNull();
    }

    @Test
    void aVersionCreatedWithoutVoiceConfigIsUnset() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());

        assertThat(version.getVoiceId()).isNull();
        assertThat(version.getLanguageCode()).isNull();
        assertThat(version.getLlmModel()).isNull();
        assertThat(version.getVoiceConfig()).isEqualTo(AgentVoiceConfig.UNSET);
    }

    @Test
    void aVoiceConfigPersistsThroughAConversationFlowVersionAndSurvivesAReload() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVoiceConfig config = new AgentVoiceConfig("cimo", "en-US", "gpt-4.1");

        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph(), config);

        assertThat(version.getVoiceId()).isEqualTo("cimo");
        assertThat(version.getLanguageCode()).isEqualTo("en-US");
        assertThat(version.getLlmModel()).isEqualTo("gpt-4.1");

        AgentVersion reloaded = agentVersionRepository.findByVersionId(version.getVersionId()).orElseThrow();
        assertThat(reloaded.getVoiceConfig()).isEqualTo(config);
    }

    @Test
    void aVoiceConfigPersistsThroughASinglePromptVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVoiceConfig config = new AgentVoiceConfig("meera", "hi-IN", "gpt-4.1-mini");

        AgentVersion version = agentVersionService.createSinglePromptVersion(
                agent, "You are a helpful assistant.", config);

        assertThat(version.getVoiceConfig()).isEqualTo(config);
    }

    @Test
    void aBehaviorConfigAndDynamicVariablesPersistThroughCreation() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentBehaviorConfig behavior = new AgentBehaviorConfig(
                "Hi, thanks for calling.", WhoSpeaksFirst.AGENT, 300, 1, 8, 2, true, true,
                DataRetentionPolicy.DAYS_90, PiiHandling.EVERYTHING_EXCEPT_PII);
        Map<String, String> variables = Map.of("business_name", "Torrent Power");

        AgentVersion version = agentVersionService.createConversationFlowVersion(
                agent, simpleValidGraph(), AgentVoiceConfig.UNSET, behavior, variables);

        assertThat(version.getBehaviorConfig()).isEqualTo(behavior);
        assertThat(agentVersionService.readDynamicVariables(version)).isEqualTo(variables);

        AgentVersion reloaded = agentVersionRepository.findByVersionId(version.getVersionId()).orElseThrow();
        assertThat(reloaded.getBehaviorConfig()).isEqualTo(behavior);
        assertThat(agentVersionService.readDynamicVariables(reloaded)).isEqualTo(variables);
    }

    @Test
    void aVersionCreatedWithNoDynamicVariablesReadsBackAsAnEmptyMapNotNull() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());

        assertThat(agentVersionService.readDynamicVariables(version)).isEqualTo(Map.of());
    }

    @Test
    void updateDraftOverwritesTheSameVersionRowInPlaceWithoutMintingANewVersionNumber() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());
        String originalVersionId = draft.getVersionId();

        FlowGraph newGraph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")), List.of());
        AgentBehaviorConfig behavior = new AgentBehaviorConfig(
                "New welcome", null, null, null, null, null, null, null, null, null);

        AgentVersion updated = agentVersionService.updateDraft(
                draft, null, newGraph, new AgentVoiceConfig("cimo", null, null), behavior,
                Map.of("k", "v"));

        assertThat(updated.getVersionId()).isEqualTo(originalVersionId);
        assertThat(updated.getVersionNumber()).isEqualTo(draft.getVersionNumber());
        assertThat(agentVersionService.listVersions(agent)).hasSize(1);
        assertThat(agentVersionService.readGraph(updated)).isEqualTo(newGraph);
        assertThat(updated.getVoiceId()).isEqualTo("cimo");
        assertThat(updated.getWelcomeMessage()).isEqualTo("New welcome");
        assertThat(agentVersionService.readDynamicVariables(updated)).isEqualTo(Map.of("k", "v"));
    }

    @Test
    void updateDraftReplacesRatherThanMerges() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createConversationFlowVersion(
                agent, simpleValidGraph(), new AgentVoiceConfig("cimo", "en-US", "gpt-4.1"));

        // Sending AgentVoiceConfig.UNSET must actually clear the previously-set voice, not leave it
        // untouched -- full-replace semantics, the same as AgentVersionUpdateRequest's own javadoc
        // states.
        agentVersionService.updateDraft(
                draft, null, simpleValidGraph(), AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET, null);

        assertThat(draft.getVoiceId()).isNull();
        assertThat(draft.getLanguageCode()).isNull();
    }

    @Test
    void updateDraftRefusesAVersionThatIsNotADraft() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion promoted = agentVersionService.promote(
                agentVersionService.createConversationFlowVersion(agent, simpleValidGraph()),
                AgentVersionStatus.PRODUCTION, "ops@holos");

        assertThatThrownBy(() -> agentVersionService.updateDraft(
                promoted, null, simpleValidGraph(), AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PRODUCTION");
    }

    @Test
    void updateDraftValidatesTheGraphBeforeWritingAnything() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createConversationFlowVersion(agent, simpleValidGraph());
        FlowGraph backwardGraph = new FlowGraph(
                List.of(
                        new FlowNode("act", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("intake", WorkflowPhase.INTAKE, "meter_reading_submission")
                ),
                List.of(new FlowEdge("act", "intake"))
        );

        assertThatThrownBy(() -> agentVersionService.updateDraft(
                draft, null, backwardGraph, AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET, null))
                .isInstanceOf(FlowGraphValidationException.class);

        // The original graph must survive an update attempt that fails validation.
        AgentVersion reloaded = agentVersionRepository.findByVersionId(draft.getVersionId()).orElseThrow();
        assertThat(agentVersionService.readGraph(reloaded)).isEqualTo(simpleValidGraph());
    }

    @Test
    void updateDraftRequiresNonBlankPromptTextForASinglePromptVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createSinglePromptVersion(agent, "Original prompt.");

        assertThatThrownBy(() -> agentVersionService.updateDraft(
                draft, "  ", null, AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET, null))
                .isInstanceOf(FlowGraphValidationException.class);
    }

    @Test
    void updateDraftOnASinglePromptVersionChangesThePromptText() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Utilities agent", "utilities");
        AgentVersion draft = agentVersionService.createSinglePromptVersion(agent, "Original prompt.");

        AgentVersion updated = agentVersionService.updateDraft(
                draft, "Updated prompt.", null, AgentVoiceConfig.UNSET, AgentBehaviorConfig.UNSET, null);

        assertThat(updated.getPromptText()).isEqualTo("Updated prompt.");
        assertThat(updated.getVersionId()).isEqualTo(draft.getVersionId());
    }

    private FlowGraph simpleValidGraph() {
        return new FlowGraph(
                List.of(
                        new FlowNode("intake", WorkflowPhase.INTAKE, "meter_reading_submission"),
                        new FlowNode("act", WorkflowPhase.ACTION, "meter_reading_submission")
                ),
                List.of(new FlowEdge("intake", "act"))
        );
    }
}
